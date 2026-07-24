package com.gateway.inbound.auth.security;

import com.gateway.inbound.auth.client.oauth.AuthServiceClient;
import com.gateway.inbound.auth.loggers.Loggers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.Set;

@Component
public class GatewayFilter implements GlobalFilter {

    @Autowired
    private AuthServiceClient authClient;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();

        ServerHttpResponse response = exchange.getResponse();

        if (HttpMethod.OPTIONS.equals(request.getMethod())) {
            Loggers.GATEWAY_LOGGER.info("Reached gateway – bypassing auth for OPTIONS preflight request");
            return chain.filter(exchange);
        }

        String rawToken = request.getHeaders().getFirst("ACCESS_TOKEN");
        if (rawToken == null) {
            String authHeader = request.getHeaders().getFirst("Authorization");
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                rawToken = authHeader.substring(7);
            }
        }
        final String accessTokenUUID = rawToken;

        // Use the ORIGINAL pre-rewrite URI so that service and path are extracted
        // from /backend_service/api/jobs, not from the rewritten /api/jobs.
        // Without this, the resource-access-check sends service=api/path=/jobs which
        // never matches the MySQL resource configured for service=backend_service.
        Set<URI> originalUris = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_ORIGINAL_REQUEST_URL_ATTR);
        URI originalUri = (originalUris != null && !originalUris.isEmpty())
                ? originalUris.iterator().next()
                : request.getURI();
        String requestURI = originalUri.getPath();

        String[] parts = requestURI.split("/", 3);
        String service = parts.length > 1 ? parts[1] : "";

        if ("oauth-service".equals(service)) {
            Loggers.GATEWAY_LOGGER.info("Reached gateway – bypassing auth for oauth-service");
            return chain.filter(exchange);
        }

        String resourcePath = parts.length == 3 ? "/" + parts[2] : requestURI;

        Loggers.GATEWAY_LOGGER.info(
                "Received request accessTokenUUID={} requestURI={} resourcePath={}",
                accessTokenUUID, requestURI, resourcePath
        );

        if (accessTokenUUID == null) {
            return writeError(response, HttpStatus.UNAUTHORIZED,
                    "Token missing");
        }

        Loggers.GATEWAY_LOGGER.info("Validating accessToken {}", accessTokenUUID);


        return authClient.validateToken(accessTokenUUID)
                .flatMap(isValid -> {

                    if (!isValid) {
                        return writeError(response, HttpStatus.UNAUTHORIZED, "Invalid or expired access token");
                    }

                    Loggers.GATEWAY_LOGGER.info("Checking resource access {} service {} for token {}",
                            resourcePath,service, accessTokenUUID);


                    return authClient.checkResourceAccess(accessTokenUUID, service ,resourcePath)
                            .flatMap(accessResponse -> {

                                if (accessResponse == null
                                        || !accessResponse.isSuccess()) {

                                    return writeError(response, HttpStatus.FORBIDDEN, "Client does not have access to this resource");
                                }

                                Loggers.GATEWAY_LOGGER.info("Access granted for token {}", accessTokenUUID);

                                ServerHttpRequest mutatedRequest = request.mutate()
                                        .header("X-Client-ID", accessResponse.getClientId())
                                        .header("X-Gateway-Secret", "hire1percent_gateway_secret_key_2026")
                                        .build();

                                ServerWebExchange mutatedExchange = exchange.mutate()
                                        .request(mutatedRequest)
                                        .build();

                                return chain.filter(mutatedExchange);
                            });
                });
    }

    private Mono<Void> writeError(ServerHttpResponse response,
                                  HttpStatus status,
                                  String message) {

        response.setStatusCode(status);
        response.getHeaders().add("Content-Type", "application/json");

        byte[] bytes = String.format("{\"status\": %d, \"error\": \"%s\"}",
                status.value(), message
        ).getBytes();

        return response.writeWith(Mono.just(response.bufferFactory().wrap(bytes)));
    }
}
