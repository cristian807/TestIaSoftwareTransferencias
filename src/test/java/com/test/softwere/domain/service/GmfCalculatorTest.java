package com.test.softwere.domain.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GmfCalculatorTest {

	private static final long CAP = 18_330_900L;

	private final GmfCalculator calculator =
			new GmfCalculator(new BankPolicy("0011", 4, CAP, 5_000_000L, 250_000_000L));

	@Test
	void nonExemptAccountPaysFourPerThousand() {
		GmfCalculator.Quote quote = calculator.calculate(2_000_000, false, 0);
		assertEquals(8_000, quote.gmf());
		assertEquals(0, quote.exemptAmount());
	}

	@Test
	void roundsToNearestPeso() {
		assertEquals(3_992, calculator.calculate(998_000, false, 0).gmf());
		assertEquals(2_072, calculator.calculate(518_000, false, 0).gmf());
		assertEquals(2, calculator.calculate(500, false, 0).gmf());   // 2,0
		assertEquals(1, calculator.calculate(125, false, 0).gmf());   // 0,5 -> sube
		assertEquals(0, calculator.calculate(124, false, 0).gmf());   // 0,496 -> baja
	}

	@Test
	void exemptAccountWithinCapPaysNothing() {
		GmfCalculator.Quote quote = calculator.calculate(900_000, true, 2_500_000);
		assertEquals(0, quote.gmf());
		assertEquals(900_000, quote.exemptAmount());
	}

	@Test
	void exemptAccountPaysOnlyOnTheExcessOverTheCap() {
		// S03: acumulado 18.000.000 + 1.000.000; caben 330.900, el excedente 669.100 paga 4 por mil.
		GmfCalculator.Quote quote = calculator.calculate(1_000_000, true, 18_000_000);
		assertEquals(2_676, quote.gmf());
		assertEquals(330_900, quote.exemptAmount());
	}

	@Test
	void exemptAccountOverTheCapPaysOnFullAmount() {
		GmfCalculator.Quote quote = calculator.calculate(1_000_000, true, CAP);
		assertEquals(4_000, quote.gmf());
		assertEquals(0, quote.exemptAmount());
	}
}
