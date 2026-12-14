package com.test.softwere.application.dto;

import com.test.softwere.domain.entity.Movement;
import com.test.softwere.domain.entity.MovementType;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public record MovementResponse(
		UUID id,
		MovementType tipo,
		long monto,
		UUID transferenciaId,
		String fecha) {

	public static MovementResponse from(Movement m, ZoneId zone) {
		return new MovementResponse(m.id(), m.type(), m.amount(), m.transferId(),
				DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(m.createdAt().atZone(zone)));
	}
}
