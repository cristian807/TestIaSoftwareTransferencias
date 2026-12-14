package com.test.softwere.infrastructure.config;

import com.test.softwere.application.usecase.CreateTransferUseCase;
import com.test.softwere.application.usecase.GetTransferUseCase;
import com.test.softwere.application.usecase.ListAccountMovementsUseCase;
import com.test.softwere.application.usecase.ReconcilePendingTransfersUseCase;
import com.test.softwere.application.usecase.SettleTransferUseCase;
import com.test.softwere.domain.gateway.PaymentNetworkGateway;
import com.test.softwere.domain.repository.AccountRepository;
import com.test.softwere.domain.repository.MovementRepository;
import com.test.softwere.domain.repository.TransactionRunner;
import com.test.softwere.domain.repository.TransferRepository;
import com.test.softwere.domain.service.BankPolicy;
import com.test.softwere.domain.service.GmfCalculator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/** Composition root: la capa de aplicación se ensambla aquí y no conoce a Spring. */
@Configuration
public class ApplicationConfig {

	@Bean
	Clock clock(BankProperties bank) {

        return Clock.system(ZoneId.of(bank.timezone()));
	}

	@Bean
	BankPolicy bankPolicy(BankProperties bank) {
		return new BankPolicy(bank.code(), bank.gmfRatePerThousand(), bank.exemptMonthlyCap(),
				bank.personalDailyLimit(), bank.businessDailyLimit());
	}

	@Bean
	GmfCalculator gmfCalculator(BankPolicy policy) {

        return new GmfCalculator(policy);
	}

	@Bean
	SettleTransferUseCase settleTransferUseCase(TransferRepository transfers, AccountRepository accounts,
			MovementRepository movements, TransactionRunner transactions, PaymentNetworkGateway gateway,
			Clock clock, BankPolicy policy) {
		return new SettleTransferUseCase(transfers, accounts, movements, transactions, gateway, clock,
				policy.bankCode());
	}

	@Bean
	CreateTransferUseCase createTransferUseCase(AccountRepository accounts, TransferRepository transfers,
			MovementRepository movements, TransactionRunner transactions, GmfCalculator gmfCalculator,
			BankPolicy policy, SettleTransferUseCase settle, Clock clock) {
		return new CreateTransferUseCase(accounts, transfers, movements, transactions, gmfCalculator, policy,
				settle, clock);
	}

	@Bean
	GetTransferUseCase getTransferUseCase(TransferRepository transfers, Clock clock) {
		return new GetTransferUseCase(transfers, clock);
	}

	@Bean
	ListAccountMovementsUseCase listAccountMovementsUseCase(AccountRepository accounts,
			MovementRepository movements, Clock clock) {
		return new ListAccountMovementsUseCase(accounts, movements, clock);
	}

	@Bean
	ReconcilePendingTransfersUseCase reconcilePendingTransfersUseCase(TransferRepository transfers,
			PaymentNetworkGateway gateway, SettleTransferUseCase settle, Clock clock,
			ReconciliationProperties properties) {
		return new ReconcilePendingTransfersUseCase(transfers, gateway, settle, clock, properties.minAge(),
				properties.batchSize(), properties.concurrency());
	}
}
