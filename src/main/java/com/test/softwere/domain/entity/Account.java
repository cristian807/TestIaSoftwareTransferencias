package com.test.softwere.domain.entity;

import com.test.softwere.domain.exception.AccountNotActiveException;
import com.test.softwere.domain.exception.DailyLimitExceededException;
import com.test.softwere.domain.exception.InsufficientFundsException;

import java.time.LocalDate;
import java.time.YearMonth;

/** Cuenta origen. Inmutable: cada operación devuelve el nuevo estado. Montos en COP enteros. */
public record Account(
		String number,
		AccountType type,
		String holderDocument,
		AccountStatus status,
		long availableBalance,
		boolean gmfExempt,
		long exemptAccumulatedMonth,
		YearMonth exemptMonth,
		long dailyAccumulated,
		LocalDate dailyDate) {

	/** Reinicia los acumulados que ya no corresponden al día / mes actual (en hora Colombia). */
	public Account rolloverTo(LocalDate today) {
		boolean sameDay = today.equals(dailyDate);
		YearMonth month = YearMonth.from(today);
		boolean sameMonth = month.equals(exemptMonth);
		if (sameDay && sameMonth) {
			return this;
		}
		return new Account(number, type, holderDocument, status, availableBalance, gmfExempt,
				sameMonth ? exemptAccumulatedMonth : 0, month,
				sameDay ? dailyAccumulated : 0, today);
	}

	/** Retiene el débito total (monto + GMF) sobre el saldo disponible. */
	public Account reserve(long amount, long gmf, long exemptAmount, long dailyLimit) {
		if (status != AccountStatus.ACTIVA) {
			throw new AccountNotActiveException();
		}
		if (availableBalance < amount + gmf) {
			throw new InsufficientFundsException();
		}
		if (dailyAccumulated + amount > dailyLimit) {
			throw new DailyLimitExceededException();
		}
		return new Account(number, type, holderDocument, status, availableBalance - amount - gmf, gmfExempt,
				exemptAccumulatedMonth + exemptAmount, exemptMonth, dailyAccumulated + amount, dailyDate);
	}

	/** Revierte una retención; los acumulados solo se descuentan si siguen en el mismo día / mes. */
	public Account release(long amount, long gmf, long exemptAmount, LocalDate transferDay) {
		long daily = transferDay.equals(dailyDate) ? Math.max(0, dailyAccumulated - amount) : dailyAccumulated;
		long exempt = YearMonth.from(transferDay).equals(exemptMonth)
				? Math.max(0, exemptAccumulatedMonth - exemptAmount) : exemptAccumulatedMonth;
		return new Account(number, type, holderDocument, status, availableBalance + amount + gmf, gmfExempt,
				exempt, exemptMonth, daily, dailyDate);
	}
}
