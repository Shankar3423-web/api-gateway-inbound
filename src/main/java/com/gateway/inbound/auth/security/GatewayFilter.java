package com.gateway.inbound.auth.security;

import com.gateway.inbound.auth.client.oauth.AuthServiceClient;
import com.gateway.inbound.auth.loggers.Loggers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class GatewayFilter implements GlobalFilter {

    @Autowired
    private AuthServiceClient authClient;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();

        ServerHttpResponse response = exchange.getResponse();

        String accessTokenUUID = request.getHeaders().getFirst("ACCESS_TOKEN");

        String requestURI = request.getURI().getPath();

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

                                return chain.filter(exchange);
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
