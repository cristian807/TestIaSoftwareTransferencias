package com.test.softwere.domain.exception;

public class AccountNotActiveException extends DomainException {

	public AccountNotActiveException() {
		super("CUENTA_NO_ACTIVA", "La cuenta origen no está activa");
	}
}
