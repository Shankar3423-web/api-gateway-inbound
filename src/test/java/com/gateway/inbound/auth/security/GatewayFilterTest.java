package com.gateway.inbound.auth.security;

import com.gateway.inbound.auth.client.oauth.AuthServiceClient;
import com.gateway.inbound.auth.models.response.AuthResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class GatewayFilterTest {

    @Mock
    private AuthServiceClient authClient;

    @Mock
    private GatewayFilterChain chain;

    @InjectMocks
    private GatewayFilter gatewayFilter;

    @BeforeEach
    public void setup() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    public void testFilter_MissingToken_ReturnsUnauthorized() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/backend_service/api/jobs")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(chain.filter(any())).thenReturn(Mono.empty());

        Mono<Void> result = gatewayFilter.filter(exchange, chain);

        StepVerifier.create(result)
                .verifyComplete();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    public void testFilter_BypassOauthService() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/oauth-service/oauth/validate-token")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(chain.filter(any())).thenReturn(Mono.empty());

        Mono<Void> result = gatewayFilter.filter(exchange, chain);

        StepVerifier.create(result)
                .verifyComplete();

        verify(chain, times(1)).filter(exchange);
        assertNotEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    public void testFilter_InvalidToken_ReturnsUnauthorized() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/backend_service/api/jobs")
                .header("ACCESS_TOKEN", "invalid-token-uuid")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(authClient.validateToken("invalid-token-uuid")).thenReturn(Mono.just(false));

        Mono<Void> result = gatewayFilter.filter(exchange, chain);

        StepVerifier.create(result)
                .verifyComplete();

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
    }

    @Test
    public void testFilter_ForbiddenAccess_ReturnsForbidden() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/backend_service/api/jobs")
                .header("ACCESS_TOKEN", "valid-token-uuid")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(authClient.validateToken("valid-token-uuid")).thenReturn(Mono.just(true));
        
        AuthResponse authResponse = AuthResponse.builder()
                .success(false)
                .code("ACCESS_DENIED")
                .build();
        when(authClient.checkResourceAccess(eq("valid-token-uuid"), eq("backend_service"), anyString()))
                .thenReturn(Mono.just(authResponse));

        Mono<Void> result = gatewayFilter.filter(exchange, chain);

        StepVerifier.create(result)
                .verifyComplete();

        assertEquals(HttpStatus.FORBIDDEN, exchange.getResponse().getStatusCode());
    }

    @Test
    public void testFilter_ValidAccess_InjectsClientIdHeader() {
        MockServerHttpRequest request = MockServerHttpRequest.get("/backend_service/api/jobs")
                .header("ACCESS_TOKEN", "valid-token-uuid")
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        when(authClient.validateToken("valid-token-uuid")).thenReturn(Mono.just(true));
        
        AuthResponse authResponse = AuthResponse.builder()
                .success(true)
                .code("ACCESS_GRANTED")
                .clientId("test-client-id")
                .build();
        when(authClient.checkResourceAccess(eq("valid-token-uuid"), eq("backend_service"), anyString()))
                .thenReturn(Mono.just(authResponse));

        when(chain.filter(any(ServerWebExchange.class))).thenAnswer(invocation -> {
            ServerWebExchange mutatedExchange = invocation.getArgument(0);
            String clientIdHeader = mutatedExchange.getRequest().getHeaders().getFirst("X-Client-ID");
            String secretHeader = mutatedExchange.getRequest().getHeaders().getFirst("X-Gateway-Secret");
            assertEquals("test-client-id", clientIdHeader);
            assertEquals("hire1percent_gateway_secret_key_2026", secretHeader);
            return Mono.empty();
        });

        Mono<Void> result = gatewayFilter.filter(exchange, chain);

        StepVerifier.create(result)
                .verifyComplete();

        verify(chain, times(1)).filter(any(ServerWebExchange.class));
    }
}
