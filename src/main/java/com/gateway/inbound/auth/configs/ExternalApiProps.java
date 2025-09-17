package com.gateway.inbound.auth.configs;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.extern.slf4j.Slf4j;

@Component
@ConfigurationProperties(prefix = "app.external")
@Slf4j
public class ExternalApiProps {

	private String baseUrl;

	public String getBaseUrl() {
		return baseUrl;
	}

	public void setBaseUrl(String baseUrl) {
		log.info("baseUrl :::" + baseUrl);
		this.baseUrl = baseUrl;
	}
}
