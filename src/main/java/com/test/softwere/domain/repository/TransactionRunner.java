package com.test.softwere.domain.repository;

import reactor.core.publisher.Mono;

/** Unidad de trabajo: abstrae la transaccional para que los casos de uso no dependan de Spring. */
public interface TransactionRunner {

	<T> Mono<T> inTransaction(Mono<T> work);
}
