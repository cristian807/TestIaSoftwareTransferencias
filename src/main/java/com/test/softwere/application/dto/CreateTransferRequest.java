package com.test.softwere.application.dto;

import java.math.BigDecimal;

public record CreateTransferRequest(
		String cuentaOrigen,
		String bancoDestino,
		String cuentaDestino,
		String documentoBeneficiario,
		BigDecimal monto
) {
}
