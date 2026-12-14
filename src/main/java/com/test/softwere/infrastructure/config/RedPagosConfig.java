package com.test.softwere.infrastructure.config;

import com.test.softwere.domain.gateway.PaymentNetworkGateway;
import com.test.softwere.infrastructure.redpagos.RedPagosGateway;
import com.test.softwere.infrastructure.redpagos.RedPagosProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

@Configuration
public class RedPagosConfig {

	@Bean
	PaymentNetworkGateway paymentNetworkGateway(RedPagosProperties properties) {
		if (properties.apiKey() == null || properties.apiKey().isBlank()) {
			throw new IllegalStateException("REDPAGOS_API_KEY es obligatoria");
		}
		ConnectionProvider pool = ConnectionProvider.builder("redpagos")
				.maxConnections(properties.maxConnections())
				.pendingAcquireTimeout(properties.timeout())
				.build();
		WebClient client = WebClient.builder()
				.baseUrl(properties.baseUrl())
				.defaultHeader("X-Api-Key", properties.apiKey())
				.clientConnector(new ReactorClientHttpConnector(HttpClient.create(pool)))
				.build();
		return new RedPagosGateway(client, properties);
	}
}
