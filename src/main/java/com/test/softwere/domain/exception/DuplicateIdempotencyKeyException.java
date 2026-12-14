package com.test.softwere.domain.exception;

/** Violación de unicidad de la Idempotency-Key: otra solicitud concurrente ya la registró. */
public class DuplicateIdempotencyKeyException extends DomainException {

	public DuplicateIdempotencyKeyException() {
		super("IDEMPOTENCY_KEY_DUPLICADA", "La Idempotency-Key ya fue registrada");
	}
}
