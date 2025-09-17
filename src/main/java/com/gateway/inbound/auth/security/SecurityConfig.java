package com.gateway.inbound.auth.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;


@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http,
            CustomReactiveAuthEntryPoint reactiveAuthEntryPoint,
            ResourceAccessFilter resourceAccessFilter) {

        http
            .csrf(csrf -> csrf.disable())
            .authorizeExchange(exchanges -> exchanges
                .pathMatchers("/oauth2/token").permitAll()
                .anyExchange().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> 
                oauth2.jwt(jwtSpec -> {})
                     .authenticationEntryPoint(reactiveAuthEntryPoint)
            );
           // .addFilterAfter(resourceAccessFilter, SecurityWebFiltersOrder.AUTHENTICATION);

        return http.build();
    }
}

