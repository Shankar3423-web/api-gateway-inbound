package com.gateway.inbound.auth.exception;

import org.springframework.http.HttpStatus;

import com.gateway.inbound.auth.model.ErrorResponse;

public class ForbiddenExcpetion  extends RuntimeException {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private final String error;

	public ForbiddenExcpetion(String error, String message) {
		super(message);
		this.error = error;
	}

	public String getError() {
		return error;
	}

	public ErrorResponse toErrorResponse() {
		return new ErrorResponse(HttpStatus.FORBIDDEN.value(), error, HttpStatus.FORBIDDEN.getReasonPhrase());
	}
}
