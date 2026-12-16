package com.fernandozx.franchisemanager.infrastructure.config;

import com.fernandozx.franchisemanager.infrastructure.config.mongo.BaseMongoProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Los clientes de Mongo (reactivo y síncrono) y el {@code reactiveMongoTemplate} los crea la
 * autoconfiguración de Spring Boot a partir de {@code spring.mongodb.*}. Así respetan
 * {@code @ServiceConnection} (Testcontainers) y {@code spring.mongodb.representation.uuid}.
 * Esta clase solo valida al arrancar que la URI y la base de datos estén definidas.
 */
@Configuration
@EnableConfigurationProperties(BaseMongoProperties.class)
public class BaseMongoConfig {
}
