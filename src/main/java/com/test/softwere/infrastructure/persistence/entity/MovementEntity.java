package com.test.softwere.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.util.UUID;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table("movements")
public class MovementEntity {

	@Id
	private UUID id;
	private String accountNumber;
	private UUID transferId;
	private String type;
	private long amount;
	private Instant createdAt;
}
