package com.test.softwere.application.usecase;

import com.test.softwere.domain.entity.Account;
import com.test.softwere.domain.entity.Movement;
import com.test.softwere.domain.entity.MovementType;
import com.test.softwere.domain.entity.Transfer;
import com.test.softwere.domain.gateway.PaymentNetworkGateway;
import com.test.softwere.domain.gateway.PaymentOrder;
import com.test.softwere.domain.gateway.PaymentOutcome;
import com.test.softwere.domain.repository.AccountRepository;
import com.test.softwere.domain.repository.MovementRepository;
import com.test.softwere.domain.repository.TransactionRunner;
import com.test.softwere.domain.repository.TransferRepository;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

/**
 * Lleva una transferencia EN_PROCESO a su estado final según lo que responda RedPagos.
 * La llamada a la red va fuera de toda transacción: no retiene conexiones de BD mientras espera.
 */
public class SettleTransferUseCase {

	private static final String DEFAULT_REJECTION = "Rechazada por RedPagos";

	private final TransferRepository transfers;
	private final AccountRepository accounts;
	private final MovementRepository movements;
	private final TransactionRunner transactions;
	private final PaymentNetworkGateway gateway;
	private final Clock clock;
	private final String bankCode;

	public SettleTransferUseCase(TransferRepository transfers, AccountRepository accounts,
			MovementRepository movements, TransactionRunner transactions, PaymentNetworkGateway gateway,
			Clock clock, String bankCode) {
		this.transfers = transfers;
		this.accounts = accounts;
		this.movements = movements;
		this.transactions = transactions;
		this.gateway = gateway;
		this.clock = clock;
		this.bankCode = bankCode;
	}

	/** Envía la orden a RedPagos (con la misma referencia en cada intento) y aplica el resultado. */
	public Mono<Transfer> execute(Transfer transfer) {
		return gateway.submit(PaymentOrder.from(transfer, bankCode))
				.flatMap(outcome -> apply(transfer, outcome));
	}

	/** Aplica un resultado ya conocido. Un resultado indeterminado deja la transferencia EN_PROCESO. */
	public Mono<Transfer> apply(Transfer transfer, PaymentOutcome outcome) {
		return switch (outcome) {
			case PaymentOutcome.Approved approved -> approve(transfer.id());
			case PaymentOutcome.Rejected rejected -> reject(transfer.id(), rejected.reason());
			case PaymentOutcome.Pending pending -> Mono.just(transfer);
			case PaymentOutcome.NotFound notFound -> Mono.just(transfer);
		};
	}

	private Mono<Transfer> approve(UUID transferId) {
		return transactions.inTransaction(transfers.findByIdForUpdate(transferId).flatMap(current -> {
			if (!current.isInProcess()) {
				return Mono.just(current);
			}
			Instant now = clock.instant();
			Transfer approved = current.approved(now);
			Mono<Void> gmfMovement = current.gmf() > 0
					? movements.save(Movement.of(current, MovementType.DEBITO_GMF, current.gmf(), now)).then()
					: Mono.empty();
			return transfers.update(approved)
					.then(movements.save(Movement.of(current, MovementType.DEBITO, current.amount(), now)))
					.then(gmfMovement)
					.thenReturn(approved);
		}));
	}

	private Mono<Transfer> reject(UUID transferId, String reason) {
		return transactions.inTransaction(transfers.findByIdForUpdate(transferId).flatMap(current -> {
			if (!current.isInProcess()) {
				return Mono.just(current);
			}
			Instant now = clock.instant();
			Transfer rejected = current.rejected(reason == null || reason.isBlank() ? DEFAULT_REJECTION : reason, now);
			return accounts.findByNumberForUpdate(current.originAccount()).flatMap(account -> {
				Account released = account.release(current.amount(), current.gmf(), current.exemptAmount(),
						current.businessDate());
				return accounts.update(released)
						.then(transfers.update(rejected))
						.then(movements.save(Movement.of(current, MovementType.LIBERACION, current.debitTotal(), now)))
						.thenReturn(rejected);
			});
		}));
	}
}
