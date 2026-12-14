package com.test.softwere.infrastructure.redpagos;

import com.sun.net.httpserver.HttpServer;
import com.test.softwere.domain.gateway.PaymentOrder;
import com.test.softwere.domain.gateway.PaymentOutcome;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Contrato con RedPagos simulado: APROBADO, RECHAZADO, 503 y respuesta que no llega a tiempo. */
class RedPagosGatewayContractTest {

	private static final PaymentOrder ORDER = new PaymentOrder("BC-0011-abc", "0011", "0011-2203-4471", "0051",
			"4455-1290-7781", "CC 1098776120", 2_000_000);

	private HttpServer server;
	private RedPagosGateway gateway;
	private final AtomicInteger calls = new AtomicInteger();
	private final AtomicReference<String> apiKey = new AtomicReference<>();
	private final AtomicReference<String> body = new AtomicReference<>();

	@BeforeEach
	void start() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		server.setExecutor(Executors.newCachedThreadPool());
		server.start();
		RedPagosProperties props = new RedPagosProperties("http://127.0.0.1:" + server.getAddress().getPort(),
				"test-key", Duration.ofMillis(1500), 1, Duration.ofMillis(10), 10);
		gateway = new RedPagosGateway(WebClient.builder().baseUrl(props.baseUrl())
				.defaultHeader("X-Api-Key", props.apiKey()).build(), props);
	}

	@AfterEach
	void stop() {
		server.stop(0);
	}

	@Test
	void approved() {
		reply("/v1/pagos", 200, "{\"referencia\":\"BC-0011-abc\",\"estado\":\"APROBADO\",\"motivo\":null}", 0);

		PaymentOutcome outcome = gateway.submit(ORDER).block();

		assertInstanceOf(PaymentOutcome.Approved.class, outcome);
		assertEquals("test-key", apiKey.get());
		assertTrue(body.get().contains("\"referencia\":\"BC-0011-abc\""));
		assertTrue(body.get().contains("\"bancoOrigen\":\"0011\""));
		assertTrue(body.get().contains("\"monto\":2000000"));
	}

	@Test
	void rejectedKeepsTheReason() {
		reply("/v1/pagos", 200, "{\"referencia\":\"BC-0011-abc\",\"estado\":\"RECHAZADO\",\"motivo\":\"Cuenta inexistente\"}", 0);

		PaymentOutcome outcome = gateway.submit(ORDER).block();

		assertEquals(new PaymentOutcome.Rejected("Cuenta inexistente"), outcome);
	}

	@Test
	void saturatedNetworkIsRetriedOnceAndThenLeftPending() {
		reply("/v1/pagos", 503, "", 0);

		PaymentOutcome outcome = gateway.submit(ORDER).block();

		assertInstanceOf(PaymentOutcome.Pending.class, outcome);
		assertEquals(2, calls.get());
	}

	@Test
	void saturatedThenAvailableIsApproved() {
		server.createContext("/v1/pagos", exchange -> {
			exchange.getRequestBody().readAllBytes();
			boolean first = calls.incrementAndGet() == 1;
			byte[] payload = first ? new byte[0]
					: "{\"referencia\":\"BC-0011-abc\",\"estado\":\"APROBADO\",\"motivo\":null}".getBytes(StandardCharsets.UTF_8);
			exchange.getResponseHeaders().add("Content-Type", "application/json");
			exchange.sendResponseHeaders(first ? 503 : 200, first ? -1 : payload.length);
			if (!first) {
				exchange.getResponseBody().write(payload);
			}
			exchange.close();
		});

		assertInstanceOf(PaymentOutcome.Approved.class, gateway.submit(ORDER).block());
		assertEquals(2, calls.get());
	}

	@Test
	void responseThatNeverArrivesIsPendingNotRejected() {
		reply("/v1/pagos", 200, "{\"referencia\":\"BC-0011-abc\",\"estado\":\"APROBADO\",\"motivo\":null}", 4_000);

		PaymentOutcome outcome = gateway.submit(ORDER).block();

		assertInstanceOf(PaymentOutcome.Pending.class, outcome);
	}

	@Test
	void queryMapsEveryRedPagosState() {
		assertEquals(new PaymentOutcome.NotFound(), queryWith("NO_EXISTE"));
		assertEquals(new PaymentOutcome.Pending(), queryWith("EN_CURSO"));
		assertEquals(new PaymentOutcome.Approved(), queryWith("APROBADO"));
	}

	private PaymentOutcome queryWith(String state) {
		reply("/v1/pagos/BC-0011-abc", 200, "{\"referencia\":\"BC-0011-abc\",\"estado\":\"" + state + "\"}", 0);
		return gateway.query("BC-0011-abc").block();
	}

	private void reply(String path, int status, String json, long delayMillis) {
		try {
			server.removeContext(path);
		} catch (IllegalArgumentException notRegisteredYet) {
			// primera vez que se registra la ruta
		}
		server.createContext(path, exchange -> {
			calls.incrementAndGet();
			apiKey.set(exchange.getRequestHeaders().getFirst("X-Api-Key"));
			body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
			try {
				Thread.sleep(delayMillis);
				byte[] payload = json.getBytes(StandardCharsets.UTF_8);
				exchange.getResponseHeaders().add("Content-Type", "application/json");
				exchange.sendResponseHeaders(status, payload.length == 0 ? -1 : payload.length);
				if (payload.length > 0) {
					exchange.getResponseBody().write(payload);
				}
			} catch (InterruptedException | IOException ignored) {
				// El cliente cortó la conexión.
			} finally {
				exchange.close();
			}
		});
	}
}
