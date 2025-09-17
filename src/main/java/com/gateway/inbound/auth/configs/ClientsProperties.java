package com.gateway.inbound.auth.configs;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Data;

@Data
@Component
@ConfigurationProperties(prefix = "clients")
public class ClientsProperties {
	private List<ClientProps> list;

}
