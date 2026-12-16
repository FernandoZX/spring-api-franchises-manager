package com.fernandozx.franchisemanager.changes;

import com.fernandozx.franchisemanager.infrastructure.config.TargetSystems;
import com.mongodb.client.model.CreateCollectionOptions;
import com.mongodb.client.model.ValidationOptions;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.List;

/**
 * Crea la colección {@code branches}: { _id: UUID (binData), name: String }. La migración _0004 la
 * amplía después con la referencia {@code franchiseId}. No es transaccional porque solo hace
 * operaciones de esquema (DDL).
 */
@TargetSystem(id = TargetSystems.MONGODB_TARGET_SYSTEM)
@Change(id = "create-branches-collection", author = "fernandozx", transactional = false)
public class _0002__CreateBranchesCollection {

    private static final String COLLECTION = "branches";

    /** Crea la colección con su validador de esquema. */
    @Apply
    public void apply(MongoTemplate mongoTemplate) {
        Document schema = new Document("bsonType", "object")
                .append("required", List.of("_id", "name"))
                .append("properties", new Document()
                        .append("_id", new Document("bsonType", "binData"))
                        .append("name", new Document("bsonType", "string")));

        mongoTemplate.getDb().createCollection(COLLECTION, new CreateCollectionOptions()
                .validationOptions(new ValidationOptions()
                        .validator(new Document("$jsonSchema", schema))));
    }

    /** Elimina la colección. */
    @Rollback
    public void rollback(MongoTemplate mongoTemplate) {
        mongoTemplate.dropCollection(COLLECTION);
    }
}
