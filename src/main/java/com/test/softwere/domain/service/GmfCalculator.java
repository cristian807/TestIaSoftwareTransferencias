package com.test.softwere.domain.service;

public class GmfCalculator {

	public record Quote(long gmf, long exemptAmount) {
	}

	private final BankPolicy policy;

	public GmfCalculator(BankPolicy policy) {
		this.policy = policy;
	}

	/**
	 * En cuenta exenta, la parte del monto que cabe en el tope mensual no paga GMF; el excedente sí.
	 * El GMF se redondea al peso más cercano (mitad hacia arriba) con aritmética entera.
	 */
	public Quote calculate(long amount, boolean exemptAccount, long exemptAccumulated) {
		long exemptAmount = 0;
		if (exemptAccount) {
			long remaining = Math.max(0, policy.exemptMonthlyCap() - exemptAccumulated);
			exemptAmount = Math.min(amount, remaining);
		}
		long taxable = amount - exemptAmount;
		long gmf = (taxable * policy.gmfRatePerThousand() + 500) / 1000;
		return new Quote(gmf, exemptAmount);
	}
}
