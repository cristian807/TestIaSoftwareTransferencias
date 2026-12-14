package com.test.softwere.domain.entity;

import java.time.Instant;
import java.util.UUID;

public record Movement(
		UUID id,
		String accountNumber,
		UUID transferId,
		MovementType type,
		long amount,
		Instant createdAt) {

	public static Movement of(Transfer transfer, MovementType type, long amount, Instant now) {
		return new Movement(UUID.randomUUID(), transfer.originAccount(), transfer.id(), type, amount, now);
	}
}
