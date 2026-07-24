package com.gateway.inbound.auth.client.oauth;

import com.gateway.inbound.auth.models.request.*;
import com.gateway.inbound.auth.models.response.AuthResponse;
import com.gateway.inbound.auth.utility.Constants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Map;

import static com.gateway.inbound.auth.utility.Constants.*;


@Component
public class AuthServiceClient {

    @Autowired
    private WebClient webClient;

    public Mono<Boolean> validateToken(String token) {
        return webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .scheme(Constants.HTTP_SCHEME)
                        .host(Constants.LOCALHOST)
                        .port(Constants.AUTH_SERVICE_PORT)
                        .path(Constants.VALIDATE_TOKEN_PATH)
                        .build()
                )
                .bodyValue(Map.of("accessTokenUUID", token))
                .retrieve()
                .bodyToMono(AuthResponse.class)
                .map(AuthResponse::isSuccess);
    }

    public Mono<AuthResponse> checkResourceAccess(String token,String service,
                                                  String resourcePath) {
        return webClient.post()
                .uri(uriBuilder -> uriBuilder
                        .scheme(Constants.HTTP_SCHEME)
                        .host(Constants.LOCALHOST)
                        .port(Constants.AUTH_SERVICE_PORT)
                        .path(Constants.CHECK_RESOURCE_ACCESS_PATH )
                        .build())
                .bodyValue(Map.of(
                        "accessTokenUUID", token,
                            "service",service,
                        "path", resourcePath
                ))
                .retrieve()
                .bodyToMono(AuthResponse.class)
                .onErrorResume(org.springframework.web.reactive.function.client.WebClientResponseException.class, ex -> {
                    // Handle 403 Forbidden or any WebClient errors gracefully
                    return Mono.just(AuthResponse.builder()
                            .success(false)
                            .code("ACCESS_DENIED")
                            .message("Access denied: " + ex.getMessage())
                            .build());
                });
    }


}


