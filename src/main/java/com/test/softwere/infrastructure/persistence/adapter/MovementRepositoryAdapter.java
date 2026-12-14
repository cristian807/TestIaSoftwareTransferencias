package com.test.softwere.infrastructure.persistence.adapter;

import com.test.softwere.domain.entity.Movement;
import com.test.softwere.domain.repository.MovementRepository;
import com.test.softwere.infrastructure.persistence.mapper.MovementMapper;
import com.test.softwere.infrastructure.persistence.repository.MovementR2dbcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;

@Repository
@RequiredArgsConstructor
public class MovementRepositoryAdapter implements MovementRepository {

	private final MovementR2dbcRepository repository;
	private final R2dbcEntityTemplate template;
	private final MovementMapper mapper;

	@Override
	public Mono<Movement> save(Movement movement) {
		return template.insert(mapper.toEntity(movement)).map(mapper::toDomain);
	}

	@Override
	public Flux<Movement> findByAccount(String accountNumber, Instant from, Instant to, int offset, int limit) {
		return repository.findPage(accountNumber, from, to, limit, offset).map(mapper::toDomain);
	}

	@Override
	public Mono<Long> countByAccount(String accountNumber, Instant from, Instant to) {
		return repository.countInRange(accountNumber, from, to);
	}
}
