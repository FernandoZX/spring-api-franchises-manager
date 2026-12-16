package com.fernandozx.franchisemanager.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerResponse;

import java.net.URI;

/** Configuración web: la ruta raíz redirige a Swagger UI. */
@Configuration
public class WebConfig {

    /** La raíz no tiene contenido propio: se redirige a la documentación de la API. */
    @Bean
    public RouterFunction<ServerResponse> rootRedirect() {
        return RouterFunctions.route()
                .GET("/", request -> ServerResponse.temporaryRedirect(URI.create("/swagger-ui.html")).build())
                .build();
    }
}
