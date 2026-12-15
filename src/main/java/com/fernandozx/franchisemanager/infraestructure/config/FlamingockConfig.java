package com.fernandozx.franchisemanager.infraestructure.config;

import io.flamingock.api.annotations.EnableFlamingock;
import io.flamingock.api.annotations.Stage;
import io.flamingock.internal.core.external.store.CommunityAuditStore;
import io.flamingock.store.mongodb.sync.MongoDBSyncAuditStore;
import io.flamingock.targetsystem.mongodb.springdata.MongoDBSpringDataTargetSystem;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.core.MongoTemplate;

@Configuration
@EnableFlamingock(stages = {
        @Stage(location = "com.fernandozx.franchisemanager.changes")
})
public class FlamingockConfig {

    @Bean
    public MongoDBSpringDataTargetSystem mongoTargetSystem(MongoTemplate mongoTemplate) {
        return new MongoDBSpringDataTargetSystem(TargetSystems.MONGODB_TARGET_SYSTEM, mongoTemplate);
    }

    @Bean
    public CommunityAuditStore auditStore(MongoDBSpringDataTargetSystem targetSystem) {
        return MongoDBSyncAuditStore.from(targetSystem);
    }
}
