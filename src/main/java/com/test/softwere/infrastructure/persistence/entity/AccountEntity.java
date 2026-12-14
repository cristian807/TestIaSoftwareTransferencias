package com.test.softwere.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Table("accounts")
public class AccountEntity {

	@Id
	private String accountNumber;
	private String type;
	private String holderDocument;
	private String status;
	private long availableBalance;
	private boolean gmfExempt;
	private long exemptAccumulatedMonth;
	private String exemptMonth;
	private long dailyAccumulated;
	private LocalDate dailyDate;
}
