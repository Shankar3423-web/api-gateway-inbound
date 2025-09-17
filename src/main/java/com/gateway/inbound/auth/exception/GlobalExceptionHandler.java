package com.gateway.inbound.auth.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.gateway.inbound.auth.model.ErrorResponse;

import reactor.core.publisher.Mono;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(ForbiddenExcpetion.class)
	public Mono<ResponseEntity<ErrorResponse>> handleForbidden(ForbiddenExcpetion ex) {
		return Mono.just(ResponseEntity.status(HttpStatus.FORBIDDEN).body(ex.toErrorResponse()));
	}

	@ExceptionHandler(InvalidClientException.class)
	public Mono<ResponseEntity<ErrorResponse>> handleInvalidClient(InvalidClientException ex) {
		return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ex.toErrorResponse()));
	}

	@ExceptionHandler(UnauthorizedException.class)
	public Mono<ResponseEntity<ErrorResponse>> handleUnauthorized(UnauthorizedException ex) {
		return Mono.just(ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(ex.toErrorResponse()));
	}

	@ExceptionHandler(JwtKeyInitializationException.class)
	public Mono<ResponseEntity<ErrorResponse>> handleJwtKeyInit(JwtKeyInitializationException ex) {
		return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ex.toErrorResponse()));
	}
	
	@ExceptionHandler(PartnerNotFoundException.class)
	public Mono<ResponseEntity<ErrorResponse>> handlePartnerNotFound(PartnerNotFoundException ex) {
		return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(ex.toErrorResponse()));
	}

	@ExceptionHandler(Exception.class)
	public Mono<ResponseEntity<ErrorResponse>> handleGeneralException(Exception ex) {
		ErrorResponse error = new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), "internal_error",
				ex.getMessage());
		return Mono.just(ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(error));
	}
}
