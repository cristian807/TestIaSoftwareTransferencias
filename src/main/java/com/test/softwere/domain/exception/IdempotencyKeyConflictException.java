package com.test.softwere.domain.exception;

/** La misma Idempotency-Key llegó con un cuerpo distinto al de la intención original. */
public class IdempotencyKeyConflictException extends DomainException {

	public IdempotencyKeyConflictException() {
		super("IDEMPOTENCY_KEY_REUTILIZADA", "La Idempotency-Key ya se usó con una solicitud diferente");
	}
}
