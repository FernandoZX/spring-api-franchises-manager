package com.fernandozx.franchisemanager.changes;

import com.fernandozx.franchisemanager.infrastructure.config.TargetSystems;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.CreateCollectionOptions;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import com.mongodb.client.model.ValidationOptions;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.List;

/**
 * Crea la colección {@code franchises}: { _id: UUID (binData), name: String }, con un índice único
 * sobre {@code name}. No es transaccional porque solo hace operaciones de esquema (DDL).
 */
@TargetSystem(id = TargetSystems.MONGODB_TARGET_SYSTEM)
@Change(id = "create-franchises-collection", author = "fernandozx", transactional = false)
public class _0001__CreateFranchisesCollection {

    private static final String COLLECTION = "franchises";

    /** Crea la colección con su validador de esquema y el índice único sobre {@code name}. */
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

        MongoCollection<Document> franchises = mongoTemplate.getCollection(COLLECTION);
        franchises.createIndex(Indexes.ascending("name"), new IndexOptions().unique(true));
    }

    /** Elimina la colección (y con ella su índice). */
    @Rollback
    public void rollback(MongoTemplate mongoTemplate) {
        mongoTemplate.dropCollection(COLLECTION);
    }
}
