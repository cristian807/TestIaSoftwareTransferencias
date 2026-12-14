package com.test.softwere.domain.repository;

import com.test.softwere.domain.entity.Account;
import reactor.core.publisher.Mono;

public interface AccountRepository {

	Mono<Account> findByNumber(String number);

	/** Bloqueo pesimista de la fila: serializa las solicitudes concurrentes sobre una misma cuenta. Requiere transacción. */
	Mono<Account> findByNumberForUpdate(String number);

	Mono<Account> update(Account account);
}
