package com.test.softwere.application.dto;

import com.test.softwere.domain.entity.Transfer;
import com.test.softwere.domain.entity.TransferStatus;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public record TransferResponse(
		UUID id,
		TransferStatus estado,
		long monto,
		long gmf,
		long debitoTotal,
		String cuentaOrigen,
		String bancoDestino,
		String cuentaDestino,
		String documentoBeneficiario,
		String motivo,
		String creadaEn) {

	public static TransferResponse from(Transfer t, ZoneId zone) {
		return new TransferResponse(t.id(), t.status(), t.amount(), t.gmf(), t.debitTotal(), t.originAccount(),
				t.destinationBank(), Masking.lastFour(t.destinationAccount()),
				Masking.lastFour(t.beneficiaryDocument()), t.rejectionReason(),
				DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(t.createdAt().atZone(zone)));
	}
}
