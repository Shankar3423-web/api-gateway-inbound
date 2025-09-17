package com.gateway.inbound.auth.exception;

import org.springframework.http.HttpStatus;

import com.gateway.inbound.auth.model.ErrorResponse;

public class PartnerNotFoundException extends RuntimeException {

	/**
	 * 
	 */
	private static final long serialVersionUID = 1L;
	private final String error;

	public PartnerNotFoundException(String error) {
		super( HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase());
		this.error = error;
	}

	public String getError() {
		return error;
	}

	public ErrorResponse toErrorResponse() {
		return new ErrorResponse(HttpStatus.INTERNAL_SERVER_ERROR.value(), error, HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase());
	}
}
