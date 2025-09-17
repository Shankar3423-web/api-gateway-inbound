package com.gateway.inbound.auth.model;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class TokenCacheEntry {
	private String accessToken;
	private Instant expiryTime;
}
