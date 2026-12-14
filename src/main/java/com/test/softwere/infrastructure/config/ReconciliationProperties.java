package com.test.softwere.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("reconciliation")
public record ReconciliationProperties(Duration minAge, int batchSize, int concurrency) {
}
