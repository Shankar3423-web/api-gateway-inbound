package com.gateway.inbound.auth.configs;

import com.gateway.inbound.auth.loggers.Loggers;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsWebFilter;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class GlobalConfig {

    @Bean
    public WebClient webClient() {
        Loggers.GATEWAY_LOGGER.info("creating webClient Bean");
        return WebClient.builder()
                .build();
    }

    @Bean
    public CorsWebFilter corsWebFilter() {
        Loggers.GATEWAY_LOGGER.info("creating CorsWebFilter Bean");
        CorsConfiguration corsConfig = new CorsConfiguration();
        corsConfig.addAllowedOriginPattern("*");
        corsConfig.addAllowedMethod("*");
        corsConfig.addAllowedHeader("*");
        corsConfig.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", corsConfig);

        return new CorsWebFilter(source);
    }
}
