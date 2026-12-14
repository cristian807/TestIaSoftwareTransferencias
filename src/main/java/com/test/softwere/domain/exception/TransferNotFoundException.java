package com.test.softwere.domain.exception;

public class TransferNotFoundException extends DomainException {

	public TransferNotFoundException() {
		super("TRANSFERENCIA_NO_ENCONTRADA", "La transferencia no existe");
	}
}
