package com.test.softwere.application.usecase;

import com.test.softwere.application.dto.CreateTransferCommand;
import com.test.softwere.application.dto.TransferResponse;
import com.test.softwere.domain.entity.Account;
import com.test.softwere.domain.entity.Movement;
import com.test.softwere.domain.entity.MovementType;
import com.test.softwere.domain.entity.Transfer;
import com.test.softwere.domain.exception.DuplicateIdempotencyKeyException;
import com.test.softwere.domain.exception.IdempotencyKeyConflictException;
import com.test.softwere.domain.exception.InvalidRequestException;
import com.test.softwere.domain.repository.AccountRepository;
import com.test.softwere.domain.repository.MovementRepository;
import com.test.softwere.domain.repository.TransactionRunner;
import com.test.softwere.domain.repository.TransferRepository;
import com.test.softwere.domain.service.BankPolicy;
import com.test.softwere.domain.service.GmfCalculator;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

@Slf4j
public class CreateTransferUseCase {

	private record Registration(Transfer transfer, boolean created) {
	}

	private final AccountRepository accounts;
	private final TransferRepository transfers;
	private final MovementRepository movements;
	private final TransactionRunner transactions;
	private final GmfCalculator gmfCalculator;
	private final BankPolicy policy;
	private final SettleTransferUseCase settle;
	private final Clock clock;

	public CreateTransferUseCase(AccountRepository accounts, TransferRepository transfers,
			MovementRepository movements, TransactionRunner transactions, GmfCalculator gmfCalculator,
			BankPolicy policy, SettleTransferUseCase settle, Clock clock) {
		this.accounts = accounts;
		this.transfers = transfers;
		this.movements = movements;
		this.transactions = transactions;
		this.gmfCalculator = gmfCalculator;
		this.policy = policy;
		this.settle = settle;
		this.clock = clock;
	}

	public Mono<TransferResponse> execute(CreateTransferCommand command) {
		if (policy.bankCode().equals(command.destinationBank())) {
			return Mono.error(new InvalidRequestException("bancoDestino debe ser de otro banco"));
		}
		return transfers.findByIdempotencyKey(command.idempotencyKey())
				.map(existing -> replay(existing, command))
				.switchIfEmpty(Mono.defer(() -> transactions.inTransaction(registerUnderLock(command))))
				.onErrorResume(DuplicateIdempotencyKeyException.class, e -> transfers
						.findByIdempotencyKey(command.idempotencyKey())
						.map(existing -> replay(existing, command))
						.switchIfEmpty(Mono.error(e)))
				.flatMap(this::settleIfNew)
				.map(transfer -> TransferResponse.from(transfer, clock.getZone()));
	}

	/** Serializa por cuenta con bloqueo de fila: no hay dos reservas simultáneas sobre el mismo saldo. */
	private Mono<Registration> registerUnderLock(CreateTransferCommand command) {
		return accounts.findByNumberForUpdate(command.originAccount())
				.switchIfEmpty(Mono.error(new InvalidRequestException("La cuenta origen no existe")))
				.flatMap(account -> transfers.findByIdempotencyKey(command.idempotencyKey())
						.map(existing -> replay(existing, command))
						.switchIfEmpty(Mono.defer(() -> reserve(account, command))));
	}

	private Mono<Registration> reserve(Account stored, CreateTransferCommand command) {
		Instant now = clock.instant();
		LocalDate today = LocalDate.now(clock);
		Account account = stored.rolloverTo(today);
		GmfCalculator.Quote quote = gmfCalculator.calculate(command.amount(), account.gmfExempt(),
				account.exemptAccumulatedMonth());
		Account reserved = account.reserve(command.amount(), quote.gmf(), quote.exemptAmount(),
				policy.dailyLimitFor(account.type()));
		Transfer transfer = Transfer.register(command.idempotencyKey(), command.fingerprint(),
				command.originAccount(), command.destinationBank(), command.destinationAccount(),
				command.beneficiaryDocument(), command.amount(), quote.gmf(), quote.exemptAmount(), today,
				policy.bankCode(), now);
		return accounts.update(reserved)
				.then(transfers.insert(transfer))
				.then(movements.save(Movement.of(transfer, MovementType.RETENCION, transfer.debitTotal(), now)))
				.thenReturn(new Registration(transfer, true));
	}

	private Registration replay(Transfer existing, CreateTransferCommand command) {
		if (!existing.requestFingerprint().equals(command.fingerprint())) {
			throw new IdempotencyKeyConflictException();
		}
		return new Registration(existing, false);
	}

	private Mono<Transfer> settleIfNew(Registration registration) {
		Transfer transfer = registration.transfer();
		if (!registration.created()) {
			return Mono.just(transfer);
		}
		// Si la liquidación falla queda EN_PROCESO y la conciliación la retoma.
		return settle.execute(transfer).onErrorResume(e -> {
			log.error("No se pudo liquidar la transferencia {}: {}", transfer.id(), e.getClass().getSimpleName());
			return Mono.just(transfer);
		});
	}
}
