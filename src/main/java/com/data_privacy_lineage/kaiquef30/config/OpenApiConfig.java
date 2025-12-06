package com.data_privacy_lineage.kaiquef30.config;

import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.OpenAPI;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI().info(new Info()
                .title("Data Privacy & Lineage API")
                .version("1.0.0")
                .description("Descoberta, Mascaramento e Lineage com políticas de consentimento (ABAC)"));
    }
}
