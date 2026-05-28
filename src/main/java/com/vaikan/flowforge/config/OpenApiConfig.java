package com.vaikan.flowforge.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI flowForgeOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("FlowForge API")
                .version("0.1.0")
                .description("Workflow definition and execution APIs for FlowForge"));
    }
}
