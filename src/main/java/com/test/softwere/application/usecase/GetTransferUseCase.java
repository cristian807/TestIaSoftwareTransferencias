package com.test.softwere.application.usecase;

import com.test.softwere.application.dto.TransferResponse;
import com.test.softwere.domain.exception.TransferNotFoundException;
import com.test.softwere.domain.repository.TransferRepository;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.util.UUID;

public class GetTransferUseCase {

	private final TransferRepository transfers;
	private final Clock clock;

	public GetTransferUseCase(TransferRepository transfers, Clock clock) {
		this.transfers = transfers;
		this.clock = clock;
	}

	public Mono<TransferResponse> execute(UUID id) {
		return transfers.findById(id)
				.switchIfEmpty(Mono.error(new TransferNotFoundException()))
				.map(transfer -> TransferResponse.from(transfer, clock.getZone()));
	}
}
