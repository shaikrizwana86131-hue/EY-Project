package com.skillsync.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI skillSyncOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("SkillSync API")
                        .description("Authenticated APIs for student placement preparation.")
                        .version("1.0.0"));
    }
}
