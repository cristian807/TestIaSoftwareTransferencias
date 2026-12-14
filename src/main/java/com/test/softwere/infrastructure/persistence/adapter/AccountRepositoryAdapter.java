package com.test.softwere.infrastructure.persistence.adapter;

import com.test.softwere.domain.entity.Account;
import com.test.softwere.domain.repository.AccountRepository;
import com.test.softwere.infrastructure.persistence.mapper.AccountMapper;
import com.test.softwere.infrastructure.persistence.repository.AccountR2dbcRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.r2dbc.core.R2dbcEntityTemplate;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Mono;

@Repository
@RequiredArgsConstructor
public class AccountRepositoryAdapter implements AccountRepository {

	private final AccountR2dbcRepository repository;
	private final R2dbcEntityTemplate template;
	private final AccountMapper mapper;

	@Override
	public Mono<Account> findByNumber(String number) {

        return repository.findById(number).map(mapper::toDomain);
	}

	@Override
	public Mono<Account> findByNumberForUpdate(String number) {
		return repository.findByNumberForUpdate(number).map(mapper::toDomain);
	}

	@Override
	public Mono<Account> update(Account account) {
		return template.update(mapper.toEntity(account)).map(mapper::toDomain);
	}
}
