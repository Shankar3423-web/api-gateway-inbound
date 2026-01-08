package com.gateway.inbound.auth.configs;

import com.gateway.inbound.auth.constants.CorrelationConstants;
import com.gateway.inbound.auth.loggers.Loggers;
import com.gateway.inbound.auth.utility.CorrelationUtils;
import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
public class CorrelationDispatcherFilter implements GlobalFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        ServerHttpRequest request = exchange.getRequest();

        String correlationID =
                request.getHeaders().getFirst(CorrelationConstants.CIDHeader);

        Loggers.GATEWAY_LOGGER.info(
                "Correlation Id from header correlationID : {}", correlationID);


        if (correlationID == null
                || !correlationID.contains(CorrelationConstants.CIDPrefix)
                || correlationID.length() < CorrelationConstants.CIDLength) {

            correlationID = CorrelationUtils.getCorrelationID();
        }

        Loggers.GATEWAY_LOGGER.info("Correlation ID of the current request correlationID {}",
                correlationID);


        exchange.getAttributes().put(CorrelationConstants.CIDHeader, correlationID);

        MDC.put("CorrelationId", correlationID);

        return chain.filter(exchange)
                .doOnError(e -> Loggers.GATEWAY_LOGGER.info("Exception while handling request", e))

                .doFinally(signalType -> {
                    MDC.remove("CorrelationId");
                });
    }
}
