package com.gateway.inbound.auth.configs;

import com.gateway.inbound.auth.loggers.Loggers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class GlobalConfig {

    @Bean
    public WebClient webClient() {
        Loggers.GATEWAY_LOGGER.info("creating webClient Bean");
        return WebClient.builder()
                .build();
    }
}
