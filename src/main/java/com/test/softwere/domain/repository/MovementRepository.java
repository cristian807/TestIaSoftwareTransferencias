package com.test.softwere.domain.repository;

import com.test.softwere.domain.entity.Movement;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

public interface MovementRepository {

	Mono<Movement> save(Movement movement);

	/** Del más reciente al más antiguo; {@code from} inclusivo, {@code to} exclusivo. */
	Flux<Movement> findByAccount(String accountNumber, Instant from, Instant to, int offset, int limit);

	Mono<Long> countByAccount(String accountNumber, Instant from, Instant to);
}
