package com.test.softwere.domain.gateway;

import com.test.softwere.domain.entity.Transfer;

public record PaymentOrder(
		String reference,
		String originBank,
		String originAccount,
		String destinationBank,
		String destinationAccount,
		String beneficiaryDocument,
		long amount) {

	public static PaymentOrder from(Transfer transfer, String originBank) {
		return new PaymentOrder(transfer.networkReference(), originBank, transfer.originAccount(),
				transfer.destinationBank(), transfer.destinationAccount(), transfer.beneficiaryDocument(),
				transfer.amount());
	}
}
