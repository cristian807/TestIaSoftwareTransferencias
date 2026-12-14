package com.test.softwere.presentation.controller;

import com.test.softwere.application.dto.MovementResponse;
import com.test.softwere.application.dto.PageResponse;
import com.test.softwere.application.usecase.ListAccountMovementsUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.LocalDate;

@RestController
@RequestMapping("/cuentas")
@RequiredArgsConstructor
public class AccountController {

	private final ListAccountMovementsUseCase listMovements;

	@GetMapping("/{numero}/movimientos")
	public Mono<PageResponse<MovementResponse>> movements(@PathVariable String numero,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
			@RequestParam(defaultValue = "0") int page,
			@RequestParam(defaultValue = "20") int size) {
		return listMovements.execute(numero, desde, hasta, page, size);
	}
}
