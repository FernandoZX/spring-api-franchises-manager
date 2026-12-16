package com.fernandozx.franchisemanager.infrastructure.config;

import io.flamingock.api.annotations.EnableFlamingock;
import io.flamingock.api.annotations.Stage;
import io.flamingock.internal.core.external.store.CommunityAuditStore;
import io.flamingock.store.mongodb.sync.MongoDBSyncAuditStore;
import io.flamingock.targetsystem.mongodb.springdata.MongoDBSpringDataTargetSystem;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;

/**
 * Configura Flamingock, que aplica al arrancar las migraciones del paquete {@code changes}: crea las
 * colecciones, sus validadores y sus índices. El registro de lo aplicado se guarda en la misma base.
 */
@Configuration
@EnableFlamingock(stages = {
        @Stage(location = "com.fernandozx.franchisemanager.changes")
})
public class FlamingockConfig {

    /** Sistema destino de las migraciones: la base MongoDB de la aplicación. */
    @Bean
    public MongoDBSpringDataTargetSystem mongoTargetSystem(MongoTemplate mongoTemplate) {
        return new MongoDBSpringDataTargetSystem(TargetSystems.MONGODB_TARGET_SYSTEM, mongoTemplate);
    }

    /** Almacén donde Flamingock registra qué migraciones ya se aplicaron. */
    @Bean
    public CommunityAuditStore auditStore(MongoDBSpringDataTargetSystem targetSystem) {
        return MongoDBSyncAuditStore.from(targetSystem);
    }
}
