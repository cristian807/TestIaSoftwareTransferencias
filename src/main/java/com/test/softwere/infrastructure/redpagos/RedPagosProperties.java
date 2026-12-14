package com.test.softwere.infrastructure.redpagos;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("redpagos")
public record RedPagosProperties(
		String baseUrl,
		String apiKey,
		Duration timeout,
		int maxRetries,
		Duration retryDelay,
		int maxConnections) {

	/** Evita que la llave termine en logs o volcados de configuración. */
	@Override
	public String toString() {
		return "RedPagosProperties[baseUrl=" + baseUrl + ", apiKey=***]";
	}
}
