package com.gateway.inbound.auth.service;

import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import com.gateway.inbound.auth.configs.ExternalApiProps;
import com.gateway.inbound.auth.configs.PartnerProps;
import com.gateway.inbound.auth.exception.PartnerNotFoundException;
import com.gateway.inbound.auth.model.PSTokenResponse;

import lombok.Data;
import lombok.extern.slf4j.Slf4j;

@Component
@Slf4j
public class TokenClient {

	private final WebClient webClient;

	public TokenClient(ExternalApiProps properties) {
		log.info("Base Url :: "+properties.getBaseUrl());
		this.webClient = WebClient.builder().baseUrl(properties.getBaseUrl()).build();
	}

	public PSTokenResponse fetchToken(PartnerProps partner) {
		// Step 1: authorize
		
		AuthorizeResponse authResponse = webClient.post().uri("/oauth/authorize")
				.bodyValue(new AuthorizeRequest("CLIENT_CREDENTIALS",
						new ClientDetails(partner.getPartnerId(), partner.getPartnerSecret())))
				.retrieve().bodyToMono(AuthorizeResponse.class).block();

		log.info("authResponse :: " + authResponse);
		if (authResponse == null || authResponse.getAuthCode() == null) {
			log.info("Unable to fetch authCode from PS " + partner.getPartnerId());
			throw new PartnerNotFoundException("Failed to get authCode for partner " + partner.getPartnerId());
		}

		// Step 2: getToken
		PSTokenResponse tokenResponse = webClient.post().uri("/oauth/getToken")
				.bodyValue(new TokenRequest(authResponse.getAuthCode(), "CLIENT_CREDENTIALS",
						new ClientDetails(partner.getPartnerId(), null)))
				.retrieve().bodyToMono(PSTokenResponse.class).block();

		log.info("tokenResponse :: " + tokenResponse);
		if (tokenResponse == null || tokenResponse.getAccessToken() == null) {
			log.info("Unable to fetch accessToken from PS " + partner.getPartnerId());
			throw new PartnerNotFoundException("Failed to get authCode for partner " + partner.getPartnerId());
		}

		return tokenResponse;
	}

	// === DTOs ===
	@Data
	static class ClientDetails {
		private final String partnerID;
		private final String secretCode; // only needed for authorize step
	}

	@Data
	static class AuthorizeRequest {
		private final String grantType;
		private final ClientDetails clientDetails;
	}

	@Data
	static class AuthorizeResponse {
		private String authCode;
		private String status;
		private String errorCode;
		private String errorDesc;
		private int errorId;
	}

	@Data
	static class TokenRequest {
		private final String authCode;
		private final String grantType;
		private final ClientDetails clientDetails;
	}

}
