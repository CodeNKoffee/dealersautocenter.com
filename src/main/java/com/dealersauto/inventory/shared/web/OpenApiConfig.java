package com.dealersauto.inventory.shared.web;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Configures the OpenAPI 3.0 specification exposed at {@code /v3/api-docs}
 * and the Swagger UI at {@code /swagger-ui.html}.
 *
 * <p>The {@code bearerAuth} security scheme is registered globally so that
 * the "Authorize" button in Swagger UI allows setting a JWT once for all
 * endpoints.</p>
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("Dealership Inventory API")
                .version("1.0.0")
                .description("""
                    Multi-Tenant Dealer & Vehicle Inventory – Modular Monolith
                    
                    **Authentication:** Obtain a JWT from `POST /auth/token` and click 
                    **Authorize** to set `Bearer <token>`.
                    
                    **Tenant isolation:** Every non-admin request requires the 
                    `X-Tenant-Id` header. Missing header → 400. Wrong tenant → 403.
                    """)
                .contact(new Contact()
                    .name("Hatem Soliman")
                    .email("hatem@example.com")))
            .servers(List.of(
                new Server().url("http://localhost:8080").description("Local dev")))
            .components(new Components()
                .addSecuritySchemes("bearerAuth",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("Enter your JWT token (without 'Bearer ' prefix)")))
            .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
