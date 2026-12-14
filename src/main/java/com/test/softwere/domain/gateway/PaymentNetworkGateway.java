package com.test.softwere.domain.gateway;

import reactor.core.publisher.Mono;

/** Puerto hacia la red de pagos inmediatos. Nunca emite error: lo indeterminado se expresa como {@link PaymentOutcome.Pending}. */
public interface PaymentNetworkGateway {

	/** Idempotente en la red por {@code reference}: reenviar la misma orden no aplica el pago dos veces. */
	Mono<PaymentOutcome> submit(PaymentOrder order);

	Mono<PaymentOutcome> query(String reference);
}
