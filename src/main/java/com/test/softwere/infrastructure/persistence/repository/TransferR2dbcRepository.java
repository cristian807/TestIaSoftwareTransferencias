package com.test.softwere.infrastructure.persistence.repository;

import com.test.softwere.infrastructure.persistence.entity.TransferEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

public interface TransferR2dbcRepository extends R2dbcRepository<TransferEntity, UUID> {

	@Query("SELECT * FROM transfers WHERE id = :id FOR UPDATE")
	Mono<TransferEntity> findByIdForUpdate(
            @Param("id") UUID id
    );

	Mono<TransferEntity> findByIdempotencyKey(String idempotencyKey);

	@Query("""
            SELECT * 
            FROM transfers 
            WHERE status = 'EN_PROCESO' AND updated_at < :threshold
            ORDER BY updated_at LIMIT :limit
            """)
	Flux<TransferEntity> findInProcessUpdatedBefore(
            @Param("threshold") Instant threshold,
            @Param("limit") int limit
    );
}
