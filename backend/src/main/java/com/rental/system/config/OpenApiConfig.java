package com.rental.system.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI rentalSystemOpenApi() {
        return new OpenAPI()
            .info(new Info()
                .title("Rental System API")
                .version("v0.1.0")
                .description("个人房东租房管理系统接口文档")
                .contact(new Contact().name("Rental System")));
    }
}

