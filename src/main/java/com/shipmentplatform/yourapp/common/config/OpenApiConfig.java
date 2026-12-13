package com.shipmentplatform.yourapp.common.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String BEARER_AUTH_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI shipmentAuthOpenApi() {
        return new OpenAPI()
                .addServersItem(new Server().url("/").description("Current Server"))
                .info(new Info()
                        .title("Shipment & Return Platform — Authentication API")
                        .version("v1")
                        .description("REST API for user registration, email verification, JWT login, refresh-token rotation, logout, and password reset."))
                .components(new Components()
                        .addSecuritySchemes(BEARER_AUTH_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("Paste the JWT accessToken returned by /api/v1/auth/login or /api/v1/auth/verify-email")));
    }
}
