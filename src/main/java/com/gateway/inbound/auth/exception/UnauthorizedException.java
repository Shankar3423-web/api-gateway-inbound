package com.gateway.inbound.auth.exception;

import org.springframework.http.HttpStatus;

import com.gateway.inbound.auth.model.ErrorResponse;

public class UnauthorizedException extends RuntimeException {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private final String error;

	public UnauthorizedException(String error, String message) {
		super(message);
		this.error = error;
	}

	public String getError() {
		return error;
	}

	public ErrorResponse toErrorResponse() {
		return new ErrorResponse(HttpStatus.UNAUTHORIZED.value(), error, getMessage());
	}
}
