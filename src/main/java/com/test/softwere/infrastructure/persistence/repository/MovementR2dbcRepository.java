package com.test.softwere.infrastructure.persistence.repository;

import com.test.softwere.infrastructure.persistence.entity.MovementEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.UUID;

public interface MovementR2dbcRepository extends R2dbcRepository<MovementEntity, UUID> {

	@Query("""
            SELECT * 
            FROM movements 
            WHERE account_number = :account AND created_at >= :from AND created_at < :to
            ORDER BY created_at DESC, id DESC LIMIT :limit OFFSET :offset
            """)
	Flux<MovementEntity> findPage(
            @Param("account") String account,
            @Param("from") Instant from,
			@Param("to") Instant to,
            @Param("limit") int limit,
            @Param("offset") long offset
    );

	@Query("""
           SELECT COUNT(*) 
           FROM movements 
           WHERE account_number = :account AND created_at >= :from AND created_at < :to
            """)
	Mono<Long> countInRange(
            @Param("account") String account,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
