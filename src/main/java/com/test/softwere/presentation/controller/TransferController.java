package com.test.softwere.presentation.controller;

import com.test.softwere.application.dto.CreateTransferCommand;
import com.test.softwere.application.dto.CreateTransferRequest;
import com.test.softwere.application.dto.TransferResponse;
import com.test.softwere.application.usecase.CreateTransferUseCase;
import com.test.softwere.application.usecase.GetTransferUseCase;
import com.test.softwere.domain.entity.TransferStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RestController
@RequestMapping("/transferencias")
@RequiredArgsConstructor
public class TransferController {

	private final CreateTransferUseCase createTransfer;
	private final GetTransferUseCase getTransfer;

	@PostMapping
	public Mono<ResponseEntity<TransferResponse>> create(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
			@RequestBody CreateTransferRequest request
    ) {
		return Mono.fromSupplier(() -> CreateTransferCommand.from(idempotencyKey, request))
				.flatMap(createTransfer::execute)
				.map(response -> ResponseEntity
						.status(response.estado() == TransferStatus.EN_PROCESO ? HttpStatus.ACCEPTED : HttpStatus.CREATED)
						.body(response));
	}

	@GetMapping("/{id}")
	public Mono<TransferResponse> get(@PathVariable UUID id) {

        return getTransfer.execute(id);
	}
}
