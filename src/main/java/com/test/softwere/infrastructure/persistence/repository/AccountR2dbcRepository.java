package com.test.softwere.infrastructure.persistence.repository;

import com.test.softwere.infrastructure.persistence.entity.AccountEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.r2dbc.repository.R2dbcRepository;
import org.springframework.data.repository.query.Param;
import reactor.core.publisher.Mono;

public interface AccountR2dbcRepository extends R2dbcRepository<AccountEntity, String> {

	@Query("SELECT * FROM accounts WHERE account_number = :number FOR UPDATE")
	Mono<AccountEntity> findByNumberForUpdate(
            @Param("number") String number
    );
}
