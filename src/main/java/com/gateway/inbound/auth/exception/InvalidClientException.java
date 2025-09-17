package com.gateway.inbound.auth.exception;

import org.springframework.http.HttpStatus;

import com.gateway.inbound.auth.model.ErrorResponse;

public class InvalidClientException extends RuntimeException {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private final String error;

	public InvalidClientException(String error, String message) {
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