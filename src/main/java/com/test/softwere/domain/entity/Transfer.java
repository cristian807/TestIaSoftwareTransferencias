package com.test.softwere.domain.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record Transfer(
		UUID id,
		String idempotencyKey,
		String requestFingerprint,
		String originAccount,
		String destinationBank,
		String destinationAccount,
		String beneficiaryDocument,
		long amount,
		long gmf,
		long exemptAmount,
		LocalDate businessDate,
		TransferStatus status,
		String rejectionReason,
		String networkReference,
		Instant createdAt,
		Instant updatedAt) {

	public static Transfer register(String idempotencyKey, String requestFingerprint, String originAccount,
			String destinationBank, String destinationAccount, String beneficiaryDocument, long amount, long gmf,
			long exemptAmount, LocalDate businessDate, String bankCode, Instant now) {
		UUID id = UUID.randomUUID();
		// Referencia determinista por transferencia: los reintentos hacia RedPagos la reutilizan.
		String reference = "BC-" + bankCode + "-" + id.toString().replace("-", "");
		return new Transfer(id, idempotencyKey, requestFingerprint, originAccount, destinationBank,
				destinationAccount, beneficiaryDocument, amount, gmf, exemptAmount, businessDate,
				TransferStatus.EN_PROCESO, null, reference, now, now);
	}

	public long debitTotal() {
		return amount + gmf;
	}

	public boolean isInProcess() {
		return status == TransferStatus.EN_PROCESO;
	}

	public Transfer approved(Instant now) {
		requireInProcess();
		return withStatus(TransferStatus.APROBADA, null, now);
	}

	public Transfer rejected(String reason, Instant now) {
		requireInProcess();
		return withStatus(TransferStatus.RECHAZADA, reason, now);
	}

	private void requireInProcess() {
		if (!isInProcess()) {
			throw new IllegalStateException("La transferencia ya está en estado final: " + status);
		}
	}

	private Transfer withStatus(TransferStatus newStatus, String reason, Instant now) {
		return new Transfer(id, idempotencyKey, requestFingerprint, originAccount, destinationBank,
				destinationAccount, beneficiaryDocument, amount, gmf, exemptAmount, businessDate, newStatus,
				reason, networkReference, createdAt, now);
	}
}
