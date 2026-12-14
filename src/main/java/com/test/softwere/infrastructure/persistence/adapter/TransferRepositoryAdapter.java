package com.test.softwere.infrastructure.persistence.adapter;

import com.test.softwere.domain.entity.Transfer;
import com.test.softwere.domain.exception.DuplicateIdempotencyKeyException;
import com.test.softwere.domain.repository.TransferRepository;
import com.test.softwere.infrastructure.persistence.mapper.TransferMapper;
import com.test.softwere.infrastructure.persistence.repository.TransferR2dbcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

@Repository
@RequiredArgsConstructor
public class TransferRepositoryAdapter implements TransferRepository {

	private final TransferR2dbcRepository repository;
	private final R2dbcEntityTemplate template;
	private final TransferMapper mapper;

	@Override
	public Mono<Transfer> findById(UUID id) {

        return repository.findById(id).map(mapper::toDomain);
	}

	@Override
	public Mono<Transfer> findByIdForUpdate(UUID id) {

        return repository.findByIdForUpdate(id).map(mapper::toDomain);
	}

	@Override
	public Mono<Transfer> findByIdempotencyKey(String idempotencyKey) {
		return repository.findByIdempotencyKey(idempotencyKey).map(mapper::toDomain);
	}

	@Override
	public Mono<Transfer> insert(Transfer transfer) {
		return template.insert(mapper.toEntity(transfer))
				.map(mapper::toDomain)
				.onErrorMap(DuplicateKeyException.class, e -> new DuplicateIdempotencyKeyException());
	}

	@Override
	public Mono<Transfer> update(Transfer transfer) {
		return template.update(mapper.toEntity(transfer)).map(mapper::toDomain);
	}

	@Override
	public Flux<Transfer> findInProcessUpdatedBefore(Instant threshold, int limit) {
		return repository.findInProcessUpdatedBefore(threshold, limit).map(mapper::toDomain);
	}
}
