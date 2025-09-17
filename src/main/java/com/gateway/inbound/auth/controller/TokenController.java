package com.gateway.inbound.auth.controller;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Optional;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.gateway.inbound.auth.configs.ClientProps;
import com.gateway.inbound.auth.configs.ClientsProperties;
import com.gateway.inbound.auth.exception.InvalidClientException;
import com.gateway.inbound.auth.model.TokenResponse;

import lombok.extern.slf4j.Slf4j;

@RestController
@RequestMapping("/oauth2")
@Slf4j
public class TokenController {

	private final JwtEncoder jwtEncoder;
	private final ClientsProperties clientsProperties;

	public TokenController(JwtEncoder jwtEncoder, ClientsProperties clientsProperties) {
		this.jwtEncoder = jwtEncoder;
		this.clientsProperties = clientsProperties;
	}

	@PostMapping(value = "/token")
	public ResponseEntity<TokenResponse> token(@RequestHeader("Authorization") String authorizationHeader) {

		log.info("authorizationHeader "+ authorizationHeader);
		// Validate header format
		if (authorizationHeader == null || !authorizationHeader.startsWith("Basic ")) {
			throw new InvalidClientException("invalid_client", "Missing or invalid Authorization header");
		}

		// Decode Base64 clientId:clientSecret
		String base64Credentials = authorizationHeader.substring("Basic ".length());
		String credentials = new String(Base64.getDecoder().decode(base64Credentials), StandardCharsets.UTF_8);

		// Split into clientId and clientSecret
		String[] parts = credentials.split(":", 2);
		if (parts.length != 2) {
			throw new InvalidClientException("invalid_client", "Invalid Authorization format");
		}

		String clientId = parts[0];
		String clientSecret = parts[1];

		// Validate client against configured clients
		Optional<ClientProps> clientOpt = clientsProperties.getList().stream()
				.filter(c -> c.getClientId().equals(clientId) && c.getClientSecret().equals(clientSecret)).findFirst();

		if (clientOpt.isEmpty()) {
			throw new InvalidClientException("invalid_client", "Invalid client credentials");
		}

		// Generate JWT
		Instant now = Instant.now();
		long expiry = 900; // 15 minutes

		JwtClaimsSet claims = JwtClaimsSet.builder().issuer("http://localhost:8080").issuedAt(now)
				.expiresAt(now.plusSeconds(expiry)).subject(clientId).claim("client_id", clientId).build();

		JwsHeader header = JwsHeader.with(() -> "RS256").build();
		Jwt jwt = jwtEncoder.encode(JwtEncoderParameters.from(header, claims));

		TokenResponse response = new TokenResponse(jwt.getTokenValue(), "Bearer", expiry);

		return ResponseEntity.ok(response);
	}
}
