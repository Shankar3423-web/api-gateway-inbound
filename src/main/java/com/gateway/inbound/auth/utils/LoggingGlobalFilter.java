package com.gateway.inbound.auth.utils;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.Ordered;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import lombok.extern.slf4j.Slf4j;
import reactor.core.publisher.Mono;

import java.net.URI;

@Component
@Slf4j
public class LoggingGlobalFilter implements GlobalFilter, Ordered {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        // Log the original request URI
        String originalUri = exchange.getRequest().getURI().toString();
        String accessToken = exchange.getRequest().getHeaders().getFirst("accessToken");
        log.info("accessToken: {}", accessToken);
        log.info("Original request URI: {}", originalUri);
        

        return chain.filter(exchange)
                .doOnTerminate(() -> {
                    URI proxiedUri = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);
                    log.info("Proxied URL: {}", proxiedUri);
                })
                .doOnError(e -> log.error("Error during request processing", e));
    }

    @Override
    public int getOrder() {
        // Run AFTER security (e.g. order = 0 or higher)
        return 0;
    }
}
