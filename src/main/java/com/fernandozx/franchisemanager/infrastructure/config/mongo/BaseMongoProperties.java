package com.fernandozx.franchisemanager.infrastructure.config.mongo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Propiedades {@code spring.mongodb.*} que la aplicación exige al arrancar. Si falta alguna, la
 * aplicación no arranca (validación {@code @NotBlank}).
 */
@Data
@Validated
@ConfigurationProperties(prefix = "spring.mongodb")
public class BaseMongoProperties {
    /** URI de conexión, con usuario, clave y {@code authSource} incluidos. Viene de {@code MONGODB_URI}. */
    @NotBlank
    private String uri;
    /** Nombre de la base de datos. Viene de {@code MONGODB_DATABASE}. */
    @NotBlank
    private String database;
}
