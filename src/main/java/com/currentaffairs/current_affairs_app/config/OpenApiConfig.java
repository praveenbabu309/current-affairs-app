package com.currentaffairs.current_affairs_app.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI currentAffairsOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Current Affairs API")
                        .version("v1")
                        .description("API for fetching and browsing current-affairs news."));
    }
}
