package com.test.softwere.application.dto;

import com.test.softwere.domain.exception.InvalidRequestException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/** Intención de pago ya validada. */
public record CreateTransferCommand(
		String idempotencyKey,
		String originAccount,
		String destinationBank,
		String destinationAccount,
		String beneficiaryDocument,
		long amount) {

	public static final long MAX_AMOUNT = 1_000_000_000_000L;

	private static final Pattern KEY = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");
	private static final Pattern ORIGIN_ACCOUNT = Pattern.compile("^\\d{4}-\\d{4}-\\d{4}$");
	private static final Pattern DESTINATION_ACCOUNT = Pattern.compile("^[0-9-]{6,30}$");
	private static final Pattern BANK = Pattern.compile("^\\d{4}$");

	public CreateTransferCommand {
		require(idempotencyKey != null && KEY.matcher(idempotencyKey).matches(),
				"Idempotency-Key obligatoria (1 a 64 caracteres alfanuméricos, '.', '_' o '-')");
		require(originAccount != null && ORIGIN_ACCOUNT.matcher(originAccount).matches(),
				"cuentaOrigen inválida");
		require(destinationBank != null && BANK.matcher(destinationBank).matches(), "bancoDestino inválido");
		require(destinationAccount != null && DESTINATION_ACCOUNT.matcher(destinationAccount).matches(),
				"cuentaDestino inválida");
		require(beneficiaryDocument != null && !beneficiaryDocument.isBlank() && beneficiaryDocument.length() <= 30,
				"documentoBeneficiario inválido");
		require(amount > 0 && amount <= MAX_AMOUNT, "monto debe ser un entero positivo");
	}

	public static CreateTransferCommand from(String idempotencyKey, CreateTransferRequest request) {
		if (request == null) {
			throw new InvalidRequestException("El cuerpo de la solicitud es obligatorio");
		}
		return new CreateTransferCommand(idempotencyKey, request.cuentaOrigen(), request.bancoDestino(),
				request.cuentaDestino(), request.documentoBeneficiario(), toWholePesos(request.monto()));
	}

	/** Huella de la intención: detecta la misma Idempotency-Key usada con un cuerpo distinto. */
	public String fingerprint() {
		String canonical = String.join("|", originAccount, destinationBank, destinationAccount,
				beneficiaryDocument, Long.toString(amount));
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(hash);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	private static long toWholePesos(BigDecimal value) {
		if (value == null) {
			throw new InvalidRequestException("monto es obligatorio");
		}
		try {
			return value.longValueExact();
		} catch (ArithmeticException e) {
			throw new InvalidRequestException("monto debe ser un entero en pesos, sin decimales");
		}
	}

	private static void require(boolean condition, String message) {
		if (!condition) {
			throw new InvalidRequestException(message);
		}
	}
}
