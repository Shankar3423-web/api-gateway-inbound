package com.gateway.inbound.auth.service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.gateway.inbound.auth.configs.ClientsProperties;
import com.gateway.inbound.auth.configs.PartnerProps;
import com.gateway.inbound.auth.exception.PartnerNotFoundException;
import com.gateway.inbound.auth.model.PSTokenResponse;
import com.gateway.inbound.auth.model.TokenCacheEntry;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class TokenCacheService {

	private final ClientsProperties clientsProperties;
	private final TokenClient tokenClient; // service to call /oauth/authorize and /oauth/getToken

	private final Map<String, TokenCacheEntry> tokenCache = new ConcurrentHashMap<>();
	
	private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(TokenCacheService.class);


	@PostConstruct
	public void preloadTokens() {
		log.info("Preloading partner tokens...");

		clientsProperties.getList().forEach(client -> {
			client.getPartners().forEach(partner -> {
				String partnerId = partner.getPartnerId();

				// If already cached, skip
				if (tokenCache.containsKey(partnerId)) {
					log.info("Skipping {} because already cached", partnerId);
					return;
				}

				// Otherwise fetch token
				generateTokenAndStoreInCache(partner, partnerId);
			});
		});
		log.info("tokenCache is :: ", tokenCache);
	}

	private void generateTokenAndStoreInCache(PartnerProps partner, String partnerId) {
		PSTokenResponse response = tokenClient.fetchToken(partner); // 2-step flow
		Instant expiry = Instant.now().plusSeconds(response.getExpiresIn()); // example TTL
		tokenCache.put(partnerId, new TokenCacheEntry(response.getAccessToken(), expiry));
		log.info("Cached token for partner {}", partnerId);
	}

	public String getToken(String partnerId) {
		TokenCacheEntry entry = tokenCache.get(partnerId);

		if (entry == null || entry.getExpiryTime().isBefore(Instant.now())) {
			log.info("Token for {} expired or missing, refreshing...", partnerId);

			PartnerProps partner = clientsProperties.getList().stream().flatMap(c -> c.getPartners().stream())
					.filter(p -> partnerId.equals(p.getPartnerId())).findFirst()
					.orElseThrow(() -> new PartnerNotFoundException("Partner_invalid"));

			generateTokenAndStoreInCache(partner, partner.getPartnerId());

		}

		return tokenCache.get(partnerId).getAccessToken();
	}
}
