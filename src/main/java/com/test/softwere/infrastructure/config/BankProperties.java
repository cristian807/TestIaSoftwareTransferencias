package com.test.softwere.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("bank")
public record BankProperties(
		String code,
		String timezone,
		long gmfRatePerThousand,
		long exemptMonthlyCap,
		long personalDailyLimit,
		long businessDailyLimit) {
}
