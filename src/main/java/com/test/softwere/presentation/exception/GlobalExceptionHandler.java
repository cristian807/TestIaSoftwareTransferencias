package com.test.softwere.presentation.exception;

import com.test.softwere.domain.exception.AccountNotActiveException;
import com.test.softwere.domain.exception.AccountNotFoundException;
import com.test.softwere.domain.exception.DailyLimitExceededException;
import com.test.softwere.domain.exception.DomainException;
import com.test.softwere.domain.exception.IdempotencyKeyConflictException;
import com.test.softwere.domain.exception.InsufficientFundsException;
import com.test.softwere.domain.exception.InvalidRequestException;
import com.test.softwere.domain.exception.TransferNotFoundException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ServerWebInputException;

import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Map<Class<? extends DomainException>, HttpStatus> STATUS = Map.of(
			InvalidRequestException.class, HttpStatus.BAD_REQUEST,
			AccountNotActiveException.class, HttpStatus.UNPROCESSABLE_ENTITY,
			InsufficientFundsException.class, HttpStatus.UNPROCESSABLE_ENTITY,
			DailyLimitExceededException.class, HttpStatus.UNPROCESSABLE_ENTITY,
			AccountNotFoundException.class, HttpStatus.NOT_FOUND,
			TransferNotFoundException.class, HttpStatus.NOT_FOUND,
			IdempotencyKeyConflictException.class, HttpStatus.CONFLICT);

	@ExceptionHandler(DomainException.class)
	public ResponseEntity<ErrorResponse> handleDomain(DomainException e) {
		HttpStatus status = STATUS.getOrDefault(e.getClass(), HttpStatus.INTERNAL_SERVER_ERROR);
		return ResponseEntity.status(status).body(new ErrorResponse(e.getCode(), e.getMessage()));
	}

	/** Cabecera faltante, JSON mal formado o parámetro con tipo inválido. No se refleja el contenido recibido. */
	@ExceptionHandler(ServerWebInputException.class)
	public ResponseEntity<ErrorResponse> handleBadInput(ServerWebInputException e) {
		return ResponseEntity.badRequest()
				.body(new ErrorResponse("SOLICITUD_INVALIDA", "Solicitud mal formada o con parámetros inválidos"));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> handleUnexpected(Exception e) {
		log.error("Error no controlado", e);
		return ResponseEntity.internalServerError()
				.body(new ErrorResponse("ERROR_INTERNO", "Error interno del servidor"));
	}
}
