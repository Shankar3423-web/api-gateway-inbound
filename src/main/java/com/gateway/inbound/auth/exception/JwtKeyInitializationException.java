package com.gateway.inbound.auth.exception;

import org.springframework.http.HttpStatus;

import com.gateway.inbound.auth.model.ErrorResponse;

public class JwtKeyInitializationException extends RuntimeException {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private final String error;

	public JwtKeyInitializationException(String error, String message, Throwable cause) {
		super(message, cause);
		this.error = error;
	}

	public String getError() {
		return error;
	}

	public ErrorResponse toErrorResponse() {
		return new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), error, HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase());
	}
}