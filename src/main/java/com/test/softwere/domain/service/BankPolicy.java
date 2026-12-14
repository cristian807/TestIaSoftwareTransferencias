package com.test.softwere.domain.service;

import com.test.softwere.domain.entity.AccountType;

/** Parámetros del banco. */
public record BankPolicy(
		String bankCode,
		long gmfRatePerThousand,
		long exemptMonthlyCap,
		long personalDailyLimit,
		long businessDailyLimit) {

	public long dailyLimitFor(AccountType type) {
		return switch (type) {
			case PERSONAL -> personalDailyLimit;
			case EMPRESARIAL -> businessDailyLimit;
		};
	}
}
