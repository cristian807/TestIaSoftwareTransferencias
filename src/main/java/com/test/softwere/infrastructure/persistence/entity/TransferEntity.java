package com.test.softwere.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table("transfers")
public class TransferEntity {

	@Id
	private UUID id;
	private String idempotencyKey;
	private String requestFingerprint;
	private String originAccount;
	private String destinationBank;
	private String destinationAccount;
	private String beneficiaryDocument;
	private long amount;
	private long gmf;
	private long exemptAmount;
	private LocalDate businessDate;
	private String status;
	private String rejectionReason;
	private String networkReference;
	private Instant createdAt;
	private Instant updatedAt;
}
