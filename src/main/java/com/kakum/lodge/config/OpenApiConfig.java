package com.kakum.lodge.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

/** Names the API in its OpenAPI description. */
@Configuration
@OpenAPIDefinition(
    info = @Info(title = "Kakum Lodge API", version = "1.1.0"),
    servers = @Server(url = "/"))
public class OpenApiConfig {}
