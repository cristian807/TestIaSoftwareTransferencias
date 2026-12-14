package com.test.softwere.infrastructure.redpagos;

import com.test.softwere.domain.gateway.PaymentOrder;

record RedPagosPaymentRequest(
		String referencia,
		String bancoOrigen,
		String cuentaOrigen,
		String bancoDestino,
		String cuentaDestino,
		String documentoBeneficiario,
		long monto) {

	static RedPagosPaymentRequest from(PaymentOrder o) {
		return new RedPagosPaymentRequest(o.reference(), o.originBank(), o.originAccount(), o.destinationBank(),
				o.destinationAccount(), o.beneficiaryDocument(), o.amount());
	}
}
