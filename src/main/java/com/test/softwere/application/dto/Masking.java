package com.test.softwere.application.dto;

/** Ley 1581 de 2012: fuera del núcleo bancario solo se muestran los últimos cuatro caracteres. */
public final class Masking {

	private Masking() {
	}

	public static String lastFour(String value) {
		if (value == null || value.length() <= 4) {
			return value == null ? null : "****";
		}
		return "****" + value.substring(value.length() - 4);
	}
}
