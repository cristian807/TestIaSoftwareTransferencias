package com.test.softwere.application.usecase;

import com.test.softwere.application.dto.CreateTransferCommand;
import com.test.softwere.application.dto.CreateTransferRequest;
import com.test.softwere.application.dto.TransferResponse;
import com.test.softwere.domain.entity.Account;
import com.test.softwere.domain.entity.AccountStatus;
import com.test.softwere.domain.entity.AccountType;
import com.test.softwere.domain.entity.MovementType;
import com.test.softwere.domain.entity.TransferStatus;
import com.test.softwere.domain.exception.AccountNotActiveException;
import com.test.softwere.domain.exception.DailyLimitExceededException;
import com.test.softwere.domain.exception.IdempotencyKeyConflictException;
import com.test.softwere.domain.exception.InsufficientFundsException;
import com.test.softwere.domain.exception.InvalidRequestException;
import com.test.softwere.domain.gateway.PaymentNetworkGateway;
import com.test.softwere.domain.gateway.PaymentOutcome;
import com.test.softwere.domain.service.BankPolicy;
import com.test.softwere.domain.service.GmfCalculator;
import com.test.softwere.support.InMemoryStores;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Casos S01..S12 del enunciado (sección 4.1) más la liquidación contra RedPagos. */
class CreateTransferUseCaseTest {

	private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
	private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

	private InMemoryStores.Accounts accounts;
	private InMemoryStores.Transfers transfers;
	private InMemoryStores.Movements movements;
	private PaymentOutcome networkOutcome;
	private int networkCalls;
	private CreateTransferUseCase useCase;

	@BeforeEach
	void setUp() {
		accounts = new InMemoryStores.Accounts();
		transfers = new InMemoryStores.Transfers();
		movements = new InMemoryStores.Movements();
		networkOutcome = new PaymentOutcome.Pending();
		networkCalls = 0;

		account("0011-2203-4471", AccountType.PERSONAL, AccountStatus.ACTIVA, 7_450_000, false, 0, 1_200_000);
		account("0011-2203-5582", AccountType.PERSONAL, AccountStatus.ACTIVA, 1_000_000, false, 0, 0);
		account("0011-2203-6693", AccountType.PERSONAL, AccountStatus.ACTIVA, 25_300_000, true, 18_000_000, 0);
		account("0011-2203-7704", AccountType.PERSONAL, AccountStatus.BLOQUEADA, 3_200_000, false, 0, 0);
		account("0011-2203-8815", AccountType.PERSONAL, AccountStatus.ACTIVA, 9_800_000, true, 2_500_000, 4_200_000);
		account("0090-1100-0012", AccountType.EMPRESARIAL, AccountStatus.ACTIVA, 1_820_000_000L, false, 0, 187_400_000);
		account("0090-1100-0023", AccountType.EMPRESARIAL, AccountStatus.ACTIVA, 64_000_000, false, 0, 0);
		account("0011-2203-9926", AccountType.PERSONAL, AccountStatus.ACTIVA, 520_000, false, 0, 0);

		Clock clock = Clock.fixed(Instant.parse("2026-12-14T15:00:00Z"), BOGOTA);
		BankPolicy policy = new BankPolicy("0011", 4, 18_330_900L, 5_000_000L, 250_000_000L);
		PaymentNetworkGateway gateway = new PaymentNetworkGateway() {
			@Override
			public Mono<PaymentOutcome> submit(com.test.softwere.domain.gateway.PaymentOrder order) {
				networkCalls++;
				return Mono.just(networkOutcome);
			}

			@Override
			public Mono<PaymentOutcome> query(String reference) {
				return Mono.just(networkOutcome);
			}
		};
		InMemoryStores.PassThroughTransactions tx = new InMemoryStores.PassThroughTransactions();
		SettleTransferUseCase settle = new SettleTransferUseCase(transfers, accounts, movements, tx, gateway, clock, "0011");
		useCase = new CreateTransferUseCase(accounts, transfers, movements, tx, new GmfCalculator(policy), policy,
				settle, clock);
	}

	@Test
	void s01_acceptedTransferIsRetainedAndLeftInProcess() {
		TransferResponse r = send("k-001", "0011-2203-4471", "4455-1290-7781", "CC 1098776120", 2_000_000);

		assertEquals(TransferStatus.EN_PROCESO, r.estado());
		assertEquals(8_000, r.gmf());
		assertEquals(2_008_000, r.debitoTotal());
		assertEquals(5_442_000, balance("0011-2203-4471"));
		assertEquals(3_200_000, accounts.data.get("0011-2203-4471").dailyAccumulated());
		assertEquals(List.of(MovementType.RETENCION), movementTypes());
	}

	@Test
	void s02_balanceMustCoverAmountPlusGmf() {
		assertThrows(InsufficientFundsException.class,
				() -> send("k-002", "0011-2203-5582", "6120-0045-3398", "CC 52114087", 998_000));
		assertEquals(1_000_000, balance("0011-2203-5582"));
	}

	@Test
	void s03_exemptAccountPaysGmfOnlyOnExcessOverCap() {
		TransferResponse r = send("k-003", "0011-2203-6693", "7781-0032-1145", "CC 1020554871", 1_000_000);
		assertEquals(2_676, r.gmf());
		assertEquals(18_000_000 + 330_900, accounts.data.get("0011-2203-6693").exemptAccumulatedMonth());
	}

	@Test
	void s04_blockedAccountIsRejected() {
		assertThrows(AccountNotActiveException.class,
				() -> send("k-004", "0011-2203-7704", "3302-7781-0098", "CC 80123456", 150_000));
	}

	@Test
	void s05_dailyLimitIsCheckedEvenWhenGmfIsZero() {
		assertThrows(DailyLimitExceededException.class,
				() -> send("k-005", "0011-2203-8815", "9001-2234-5567", "CC 1015443210", 900_000));
	}

	@Test
	void s06_s07_businessAccountHitsDailyLimitOnSecondTransfer() {
		TransferResponse first = send("k-006", "0090-1100-0012", "5512-0098-7741", "CC 1032778451", 62_000_000);
		assertEquals(248_000, first.gmf());
		assertThrows(DailyLimitExceededException.class,
				() -> send("k-007", "0090-1100-0012", "5512-0098-7752", "CC 1019887302", 1_000_000));
	}

	@Test
	void s08_s12_sameKeyReturnsOriginalAndDifferentBodyConflicts() {
		TransferResponse first = send("k-001", "0011-2203-4471", "4455-1290-7781", "CC 1098776120", 2_000_000);
		TransferResponse replay = send("k-001", "0011-2203-4471", "4455-1290-7781", "CC 1098776120", 2_000_000);

		assertEquals(first.id(), replay.id());
		assertEquals(1, transfers.data.size());
		assertEquals(5_442_000, balance("0011-2203-4471"));

		assertThrows(IdempotencyKeyConflictException.class,
				() -> send("k-001", "0011-2203-4471", "4455-1290-7781", "CC 1098776120", 2_500_000));
		assertEquals(1, transfers.data.size());
	}

	@Test
	void s09_shortByAFewPesosBecauseOfGmf() {
		assertThrows(InsufficientFundsException.class,
				() -> send("k-009", "0011-2203-9926", "6120-0045-4410", "CC 39445120", 518_000));
	}

	@Test
	void s10_negativeAmountIsInvalid() {
		CreateTransferRequest body = new CreateTransferRequest("0090-1100-0023", "0051", "8870-1123-0045",
				"CC 71225098", BigDecimal.valueOf(-50_000));
		assertThrows(InvalidRequestException.class, () -> CreateTransferCommand.from("k-010", body));
	}

	@Test
	void s11_acceptedTransfersCountTowardTheDailyLimit() {
		send("k-001", "0011-2203-4471", "4455-1290-7781", "CC 1098776120", 2_000_000);
		assertThrows(DailyLimitExceededException.class,
				() -> send("k-011", "0011-2203-4471", "4455-1290-7790", "CC 1098776133", 3_000_000));
	}

	@Test
	void decimalsMissingFieldsAndOwnBankAreInvalid() {
		assertThrows(InvalidRequestException.class, () -> CreateTransferCommand.from("k-1",
				new CreateTransferRequest("0011-2203-4471", "0051", "4455-1290-7781", "CC 1", new BigDecimal("1000.5"))));
		assertThrows(InvalidRequestException.class, () -> CreateTransferCommand.from(null,
				new CreateTransferRequest("0011-2203-4471", "0051", "4455-1290-7781", "CC 1", BigDecimal.TEN)));
		assertThrows(InvalidRequestException.class,
				() -> send("k-own", "0011-2203-4471", "0011-2203-5582", "CC 1", 1_000, "0011"));
	}

	@Test
	void responsesMaskBeneficiaryData() {
		TransferResponse r = send("k-001", "0011-2203-4471", "4455-1290-7781", "CC 1098776120", 2_000_000);
		assertEquals("****7781", r.cuentaDestino());
		assertEquals("****6120", r.documentoBeneficiario());
	}

	@Test
	void approvedByNetworkRecordsDebitAndGmfDebit() {
		networkOutcome = new PaymentOutcome.Approved();
		TransferResponse r = send("k-001", "0011-2203-4471", "4455-1290-7781", "CC 1098776120", 2_000_000);

		assertEquals(TransferStatus.APROBADA, r.estado());
		assertEquals(5_442_000, balance("0011-2203-4471"));
		assertEquals(List.of(MovementType.RETENCION, MovementType.DEBITO, MovementType.DEBITO_GMF), movementTypes());
	}

	@Test
	void rejectedByNetworkReleasesRetentionAndAccumulators() {
		networkOutcome = new PaymentOutcome.Rejected("Cuenta destino inexistente");
		TransferResponse r = send("k-001", "0011-2203-4471", "4455-1290-7781", "CC 1098776120", 2_000_000);

		assertEquals(TransferStatus.RECHAZADA, r.estado());
		assertEquals("Cuenta destino inexistente", r.motivo());
		assertEquals(7_450_000, balance("0011-2203-4471"));
		assertEquals(1_200_000, accounts.data.get("0011-2203-4471").dailyAccumulated());
		assertEquals(List.of(MovementType.RETENCION, MovementType.LIBERACION), movementTypes());
	}

	@Test
	void undeterminedNetworkAnswerLeavesTransferInProcessAndReplayDoesNotResend() {
		networkOutcome = new PaymentOutcome.Pending();
		send("k-001", "0011-2203-4471", "4455-1290-7781", "CC 1098776120", 2_000_000);
		send("k-001", "0011-2203-4471", "4455-1290-7781", "CC 1098776120", 2_000_000);

		assertEquals(1, networkCalls);
		assertEquals(TransferStatus.EN_PROCESO, transfers.data.values().iterator().next().status());
	}

	private TransferResponse send(String key, String origin, String destAccount, String doc, long amount) {
		return send(key, origin, destAccount, doc, amount, "0051");
	}

	private TransferResponse send(String key, String origin, String destAccount, String doc, long amount,
			String bank) {
		return useCase.execute(new CreateTransferCommand(key, origin, bank, destAccount, doc, amount)).block();
	}

	private long balance(String number) {
		return accounts.data.get(number).availableBalance();
	}

	private List<MovementType> movementTypes() {
		return movements.data.stream().map(m -> m.type()).toList();
	}

	private void account(String number, AccountType type, AccountStatus status, long balance, boolean exempt,
			long exemptAccumulated, long dailyAccumulated) {
		accounts.data.put(number, new Account(number, type, "CC 1", status, balance, exempt, exemptAccumulated,
				YearMonth.from(TODAY), dailyAccumulated, TODAY));
	}
}
