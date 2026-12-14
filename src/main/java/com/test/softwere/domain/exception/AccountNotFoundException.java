package com.test.softwere.domain.exception;

public class AccountNotFoundException extends DomainException {

	public AccountNotFoundException() {
		super("CUENTA_NO_ENCONTRADA", "La cuenta no existe");
	}
}
