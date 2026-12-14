package com.test.softwere.domain.exception;

public class InsufficientFundsException extends DomainException {

	public InsufficientFundsException() {
		super("SALDO_INSUFICIENTE", "El saldo disponible no cubre el débito total");
	}
}
