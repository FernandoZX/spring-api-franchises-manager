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
 * Creates the franchises collection: { _id: UUID (binData), name: String }.
 * Not transactional because it only performs schema (DDL) operations.
 */
@TargetSystem(id = TargetSystems.MONGODB_TARGET_SYSTEM)
@Change(id = "create-franchises-collection", author = "fernandozx", transactional = false)
public class _0001__CreateFranchisesCollection {

    private static final String COLLECTION = "franchises";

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

    @Rollback
    public void rollback(MongoTemplate mongoTemplate) {
        mongoTemplate.dropCollection(COLLECTION);
    }
}
