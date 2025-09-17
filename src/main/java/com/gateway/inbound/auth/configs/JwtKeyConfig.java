package com.gateway.inbound.auth.configs;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;

import com.gateway.inbound.auth.exception.JwtKeyInitializationException;
import com.gateway.inbound.auth.utils.Jwks;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;

@Configuration
public class JwtKeyConfig {

	@Bean
	public RSAKey rsaKey() {
		return Jwks.generateRsa();
	}

	@Bean
	public JWKSource<SecurityContext> jwkSource(RSAKey rsaKey) {
		JWKSet jwkSet = new JWKSet(rsaKey);
		return (selector, context) -> selector.select(jwkSet);
	}

	@Bean
	public JwtEncoder jwtEncoder(JWKSource<SecurityContext> jwkSource) {
		return new NimbusJwtEncoder(jwkSource);
	}

	@Bean
	public JwtDecoder jwtDecoder(RSAKey rsaKey) {
		try {
			return NimbusJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey()).build();
		} catch (Exception ex) {
			throw new JwtKeyInitializationException("jwt_key_error",
					"Failed to initialize JwtDecoder from RSA public key", ex);
		}
	}

	@Bean
	public ReactiveJwtDecoder reactiveJwtDecoder(RSAKey rsaKey) {
	    try {
	    	  return NimbusReactiveJwtDecoder.withPublicKey(rsaKey.toRSAPublicKey()).build();
		} catch (Exception ex) {
			throw new JwtKeyInitializationException("jwt_key_error",
					"Failed to initialize JwtDecoder from RSA public key", ex);
		}
	}
}
