package com.gateway.inbound.auth.models.request;


import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CheckAccessRequest {

    @NotBlank(message = "accessToken cannot be blank")
    private String accessTokenUUID;
    @NotBlank(message = "field resource cannot be blank")
    private String resource;

}
