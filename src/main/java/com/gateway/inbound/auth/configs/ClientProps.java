package com.gateway.inbound.auth.configs;

import lombok.*;

import java.util.List;

@Data
public class ClientProps {
    private String clientId;
    private String clientSecret;
    private List<String> resources;
    private List<PartnerProps> partners;
}

