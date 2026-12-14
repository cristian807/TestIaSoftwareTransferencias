package com.test.softwere.domain.repository;

import com.test.softwere.domain.entity.Transfer;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

public interface TransferRepository {

	Mono<Transfer> findById(UUID id);

	/** Requiere transacción. */
	Mono<Transfer> findByIdForUpdate(UUID id);

	Mono<Transfer> findByIdempotencyKey(String idempotencyKey);

	/** @throws com.test.softwere.domain.exception.DuplicateIdempotencyKeyException si la clave ya existe. */
	Mono<Transfer> insert(Transfer transfer);

	Mono<Transfer> update(Transfer transfer);

	Flux<Transfer> findInProcessUpdatedBefore(Instant threshold, int limit);
}
