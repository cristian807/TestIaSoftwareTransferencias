package com.test.softwere.domain.gateway;

public sealed interface PaymentOutcome {

	record Approved() implements PaymentOutcome {
	}

	record Rejected(String reason) implements PaymentOutcome {
	}

	/** Sin resultado definitivo (503, timeout, conexión cortada, EN_CURSO): no se puede asumir ni aprobado ni rechazado. */
	record Pending() implements PaymentOutcome {
	}

	/** RedPagos no conoce la referencia: el pago no se aplicó. */
	record NotFound() implements PaymentOutcome {
	}
}
