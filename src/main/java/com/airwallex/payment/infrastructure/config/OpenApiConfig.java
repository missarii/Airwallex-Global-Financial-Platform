package com.airwallex.payment.infrastructure.config;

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
 * OpenAPI 3 contract documentation, published at {@code /swagger-ui.html}.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI airwallexPaymentOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Airwallex BIAN Payment Microservice API")
                        .version("2.0.0")
                        .description("REST contract for the BIAN-aligned real-time payment engine.")
                        .contact(new Contact()
                                .name("Airwallex Platform Engineering")
                                .email("platform-engineering@airwallex.local")))
                .servers(List.of(
                        new Server().url("https://api.airwallex.local").description("Production"),
                        new Server().url("http://localhost:8080").description("Local development")))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"));
    }
}
