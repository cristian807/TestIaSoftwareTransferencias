package com.test.softwere.application.usecase;

import com.test.softwere.domain.entity.Transfer;
import com.test.softwere.domain.gateway.PaymentNetworkGateway;
import com.test.softwere.domain.gateway.PaymentOutcome;
import com.test.softwere.domain.repository.TransferRepository;
import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.Duration;

/** Resuelve transferencias que quedaron EN_PROCESO (timeout, 503 persistente o caída del proceso). */
@Slf4j
public class ReconcilePendingTransfersUseCase {

	private final TransferRepository transfers;
	private final PaymentNetworkGateway gateway;
	private final SettleTransferUseCase settle;
	private final Clock clock;
	private final Duration minAge;
	private final int batchSize;
	private final int concurrency;

	public ReconcilePendingTransfersUseCase(TransferRepository transfers, PaymentNetworkGateway gateway,
			SettleTransferUseCase settle, Clock clock, Duration minAge, int batchSize, int concurrency) {
		this.transfers = transfers;
		this.gateway = gateway;
		this.settle = settle;
		this.clock = clock;
		this.minAge = minAge;
		this.batchSize = batchSize;
		this.concurrency = concurrency;
	}

	/** @return cantidad de transferencias revisadas. */
	public Mono<Long> execute() {
		return transfers.findInProcessUpdatedBefore(clock.instant().minus(minAge), batchSize)
				.flatMap(this::reconcile, concurrency)
				.count();
	}

	private Mono<Transfer> reconcile(Transfer transfer) {
		// Se consulta antes de reenviar: reenviar a ciegas arriesga duplicar un pago ya aplicado.
		return gateway.query(transfer.networkReference())
				.flatMap(outcome -> outcome instanceof PaymentOutcome.NotFound
						? settle.execute(transfer)
						: settle.apply(transfer, outcome))
				.onErrorResume(e -> {
					log.error("Conciliación fallida para {}: {}", transfer.id(), e.getClass().getSimpleName());
					return Mono.empty();
				});
	}
}
