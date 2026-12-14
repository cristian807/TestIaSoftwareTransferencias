package com.test.softwere.application.usecase;

import com.test.softwere.application.dto.MovementResponse;
import com.test.softwere.application.dto.PageResponse;
import com.test.softwere.domain.exception.AccountNotFoundException;
import com.test.softwere.domain.exception.InvalidRequestException;
import com.test.softwere.domain.repository.AccountRepository;
import com.test.softwere.domain.repository.MovementRepository;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;

public class ListAccountMovementsUseCase {

	public static final int MAX_PAGE_SIZE = 100;

	private final AccountRepository accounts;
	private final MovementRepository movements;
	private final Clock clock;

	public ListAccountMovementsUseCase(AccountRepository accounts, MovementRepository movements, Clock clock) {
		this.accounts = accounts;
		this.movements = movements;
		this.clock = clock;
	}

	/** Las fechas se interpretan en hora Colombia; {@code hasta} es inclusivo. */
	public Mono<PageResponse<MovementResponse>> execute(String accountNumber, LocalDate from, LocalDate to,
			int page, int size) {
		if (from == null || to == null || from.isAfter(to)) {
			return Mono.error(new InvalidRequestException("Rango de fechas inválido: desde <= hasta"));
		}
		if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
			return Mono.error(new InvalidRequestException("page >= 0 y size entre 1 y " + MAX_PAGE_SIZE));
		}
		Instant start = from.atStartOfDay(clock.getZone()).toInstant();
		Instant end = to.plusDays(1).atStartOfDay(clock.getZone()).toInstant();
		return accounts.findByNumber(accountNumber)
				.switchIfEmpty(Mono.error(new AccountNotFoundException()))
				.flatMap(account -> Mono.zip(
						movements.countByAccount(accountNumber, start, end),
						movements.findByAccount(accountNumber, start, end, page * size, size)
								.map(m -> MovementResponse.from(m, clock.getZone()))
								.collectList()))
				.map(tuple -> new PageResponse<>(tuple.getT2(), page, size, tuple.getT1()));
	}
}
