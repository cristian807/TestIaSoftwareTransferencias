package com.test.softwere.infrastructure.redpagos;

import com.test.softwere.domain.gateway.PaymentNetworkGateway;
import com.test.softwere.domain.gateway.PaymentOrder;
import com.test.softwere.domain.gateway.PaymentOutcome;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

/**
 * Cliente de RedPagos. 503 significa "no se aplicó": se reintenta con la misma referencia.
 * Cualquier otra falla (timeout, corte, 4xx/5xx) es indeterminada y se devuelve como Pending.
 */
@Slf4j
public class RedPagosGateway implements PaymentNetworkGateway {

	private static final class NetworkSaturatedException extends RuntimeException {
		NetworkSaturatedException() {
			super("RedPagos respondió 503", null, false, false);
		}
	}

	private final WebClient client;
	private final RedPagosProperties properties;

	public RedPagosGateway(WebClient client, RedPagosProperties properties) {
		this.client = client;
		this.properties = properties;
	}

	@Override
	public Mono<PaymentOutcome> submit(PaymentOrder order) {
		return client.post().uri("/v1/pagos")
				.bodyValue(RedPagosPaymentRequest.from(order))
				.retrieve()
				.onStatus(status -> status.value() == 503,
						response -> response.releaseBody().then(Mono.error(new NetworkSaturatedException())))
				.bodyToMono(RedPagosPaymentResponse.class)
				.retryWhen(Retry.fixedDelay(properties.maxRetries(), properties.retryDelay())
						.filter(NetworkSaturatedException.class::isInstance))
				.map(this::toOutcome)
				.timeout(properties.timeout())
				.onErrorResume(e -> indeterminate(order.reference(), e));
	}

	@Override
	public Mono<PaymentOutcome> query(String reference) {
		return client.get().uri("/v1/pagos/{referencia}", reference)
				.retrieve()
				.bodyToMono(RedPagosPaymentResponse.class)
				.map(this::toQueryOutcome)
				.timeout(properties.timeout())
				.onErrorResume(e -> indeterminate(reference, e));
	}

	private PaymentOutcome toOutcome(RedPagosPaymentResponse response) {
		return switch (String.valueOf(response.estado())) {
			case "APROBADO" -> new PaymentOutcome.Approved();
			case "RECHAZADO" -> new PaymentOutcome.Rejected(response.motivo());
			default -> new PaymentOutcome.Pending();
		};
	}

	private PaymentOutcome toQueryOutcome(RedPagosPaymentResponse response) {
		return "NO_EXISTE".equals(response.estado()) ? new PaymentOutcome.NotFound() : toOutcome(response);
	}

	private Mono<PaymentOutcome> indeterminate(String reference, Throwable error) {
		// Solo referencia y tipo de error: nunca el cuerpo ni la llave.
		log.warn("RedPagos sin resultado definitivo referencia={} causa={}", reference,
				error.getClass().getSimpleName());
		return Mono.just(new PaymentOutcome.Pending());
	}
}
