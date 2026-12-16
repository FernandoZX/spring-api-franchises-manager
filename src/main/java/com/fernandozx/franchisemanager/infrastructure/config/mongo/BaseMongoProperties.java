package com.fernandozx.franchisemanager.infrastructure.config.mongo;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Data
@Validated
@ConfigurationProperties(prefix = "spring.mongodb")
public class BaseMongoProperties {
    @NotBlank
    private String uri;
    @NotBlank
    private String database;
}
