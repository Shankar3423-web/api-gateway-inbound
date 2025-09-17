package com.gateway.inbound.auth.model;

import lombok.Data;

@Data
public class PSTokenResponse {
	private String accessToken;
	private String refreshToken;
	private long expiresIn;
	private String status;
	private String errorCode;
	private String errorDesc;
	private String partnerID;
	private int errorId;
}