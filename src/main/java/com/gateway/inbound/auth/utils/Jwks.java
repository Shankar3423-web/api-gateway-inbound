package com.gateway.inbound.auth.utils;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.UUID;

import com.nimbusds.jose.jwk.RSAKey;

public class Jwks {

	private Jwks() {
	}

	public static RSAKey generateRsa() {
		try {
			KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
			keyPairGenerator.initialize(2048);
			KeyPair keyPair = keyPairGenerator.generateKeyPair();

			return new RSAKey.Builder((java.security.interfaces.RSAPublicKey) keyPair.getPublic())
					.privateKey(keyPair.getPrivate()).keyID(UUID.randomUUID().toString()).build();
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

}
