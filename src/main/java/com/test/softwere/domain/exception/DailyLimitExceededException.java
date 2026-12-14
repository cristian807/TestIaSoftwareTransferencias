package com.test.softwere.domain.exception;

public class DailyLimitExceededException extends DomainException {

	public DailyLimitExceededException() {
		super("LIMITE_DIARIO", "La transferencia supera el límite diario de la cuenta");
	}
}
