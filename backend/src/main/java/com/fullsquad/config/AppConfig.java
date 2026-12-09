package com.fullsquad.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
public class AppConfig {

    /** Injected into services instead of calling LocalDateTime.now() directly, so tests can fix the time. */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    /** Swagger UI: adds an "Authorize" button for HTTP Basic login. */
    @Bean
    public OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info().title("FullSquad API").version("1.0")
                        .description("Football pitch booking and open match platform"))
                .components(new Components().addSecuritySchemes("basicAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")))
                .addSecurityItem(new SecurityRequirement().addList("basicAuth"));
    }
}
