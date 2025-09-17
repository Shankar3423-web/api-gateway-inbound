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
import com.gateway.inbound.auth.exception.ForbiddenExcpetion;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

@Slf4j
@Component
public class ResourceAccessFilter implements GlobalFilter, Ordered {

    private final ClientsProperties clientsProperties;
    private final AntPathMatcher pathMatcher = new AntPathMatcher();

    public ResourceAccessFilter(ClientsProperties clientsProperties) {
        this.clientsProperties = clientsProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        log.info("Incoming request path: {}", path);

        // ✅ Allow public paths without auth
        List<String> publicPaths = List.of("/oauth2/token", "/health");
        if (publicPaths.stream().anyMatch(p -> pathMatcher.match(p, path))) {
            return chain.filter(exchange);
        }

        // ✅ Ensure we only proceed if authentication is available
        return ReactiveSecurityContextHolder.getContext()
            .map(securityContext -> securityContext.getAuthentication())
            .cast(AbstractAuthenticationToken.class)
            .flatMap(auth -> {
                Jwt jwt = (Jwt) auth.getCredentials();
                String clientId = jwt.getClaimAsString("client_id");

                log.info("clientId from JWT: {}", clientId);

                ClientProps client = clientsProperties.getList().stream()
                        .filter(c -> c.getClientId().equals(clientId))
                        .findFirst()
                        .orElse(null);

                boolean allowed = client != null &&
                        client.getResources().stream().anyMatch(pattern -> pathMatcher.match(pattern, path));

                log.info("Resource check allowed: {}", allowed);

                if (!allowed) {
                    // ✅ Reactive error instead of throw
                    return Mono.error(new ForbiddenExcpetion("invalid_access", "invalid access"));
                }

                return chain.filter(exchange);
            })
            .onErrorResume(e -> {
                // ✅ Catch reactive errors and rethrow → handled by GlobalExceptionHandler
                return Mono.error(e);
            });
    }

    @Override
    public int getOrder() {
        // Run before routing happens
        return -10;
    }
}
