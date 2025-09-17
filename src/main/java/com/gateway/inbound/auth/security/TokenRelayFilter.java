package com.gateway.inbound.auth.security;

import java.util.List;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.server.ServerWebExchange;

import com.gateway.inbound.auth.configs.ClientProps;
import com.gateway.inbound.auth.configs.ClientsProperties;
import com.gateway.inbound.auth.configs.PartnerProps;
import com.gateway.inbound.auth.exception.PartnerNotFoundException;
import com.gateway.inbound.auth.service.TokenCacheService;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class TokenRelayFilter implements GlobalFilter, Ordered {

	private final TokenCacheService tokenCacheService;
	private final ClientsProperties clientsProperties;
	private final AntPathMatcher pathMatcher = new AntPathMatcher();

	public TokenRelayFilter(TokenCacheService tokenCacheService, ClientsProperties clientsProperties) {
		this.tokenCacheService = tokenCacheService;
		this.clientsProperties = clientsProperties;
	}

	@Override
	public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
		String path = exchange.getRequest().getPath().value();
		// ✅ Allow public paths without auth
		List<String> publicPaths = List.of("/oauth2/token", "/health");
		if (publicPaths.stream().anyMatch(p -> pathMatcher.match(p, path))) {
			return chain.filter(exchange);
		}

		String partnerId = exchange.getRequest().getHeaders().getFirst("X-partner-id");
		log.info("partnerId from header: {}", partnerId);

		return ReactiveSecurityContextHolder.getContext().map(securityContext -> securityContext.getAuthentication())
				.cast(AbstractAuthenticationToken.class).flatMap(auth -> {
					Jwt jwt = (Jwt) auth.getCredentials();
					String clientId = jwt.getClaimAsString("client_id");

					log.info("clientId from JWT: {}", clientId);

					ClientProps client = clientsProperties.getList().stream()
							.filter(c -> c.getClientId().equals(clientId)).findFirst().orElse(null);

					PartnerProps partner = client.getPartners().stream().filter(p -> p.getPartnerId().equals(partnerId))
							.findFirst()
							.orElseThrow(() -> new PartnerNotFoundException("Partner not found: " + partnerId));

					String token = tokenCacheService.getToken(partner.getPartnerId());

					log.info("token is :{}", token);
					ServerWebExchange mutated = exchange.mutate()
							.request(r -> r.headers(headers -> headers.set("accessToken", token))).build();

					return chain.filter(mutated);
				}).onErrorResume(e -> {
					// ✅ Catch reactive errors and rethrow → handled by GlobalExceptionHandler
					return Mono.error(e);
				});
	}

	@Override
	public int getOrder() {
		return -5; // run after ResourceAccessFilter
	}
}
