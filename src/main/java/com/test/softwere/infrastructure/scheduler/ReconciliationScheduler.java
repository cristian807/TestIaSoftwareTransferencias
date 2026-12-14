package com.test.softwere.infrastructure.scheduler;

import com.test.softwere.application.usecase.ReconcilePendingTransfersUseCase;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReconciliationScheduler {

	private final ReconcilePendingTransfersUseCase reconcile;

	@Scheduled(fixedDelayString = "${reconciliation.interval}")
	public Mono<Void> run() {
		return reconcile.execute()
				.doOnNext(count -> {
					if (count > 0) {
						log.info("Conciliación: {} transferencias revisadas", count);
					}
				})
				.onErrorResume(e -> {
					log.error("Conciliación fallida: {}", e.getClass().getSimpleName());
					return Mono.empty();
				})
				.then();
	}
}
