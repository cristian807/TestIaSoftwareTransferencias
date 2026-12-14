package com.test.softwere.domain.exception;

public class InvalidRequestException extends DomainException {

	public InvalidRequestException(String message) {
		super("SOLICITUD_INVALIDA", message);
	}
}
