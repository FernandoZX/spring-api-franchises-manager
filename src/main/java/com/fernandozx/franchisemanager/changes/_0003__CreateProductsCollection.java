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
 * Crea la colección {@code products}: { _id: UUID (binData), name: String, stock: Int >= 0 }. La
 * migración _0004 la amplía después con la referencia {@code branchId}. No es transaccional porque
 * solo hace operaciones de esquema (DDL).
 */
@TargetSystem(id = TargetSystems.MONGODB_TARGET_SYSTEM)
@Change(id = "create-products-collection", author = "fernandozx", transactional = false)
public class _0003__CreateProductsCollection {

    private static final String COLLECTION = "products";

    /** Crea la colección con su validador de esquema (el stock debe ser un entero mayor o igual a 0). */
    @Apply
    public void apply(MongoTemplate mongoTemplate) {
        Document schema = new Document("bsonType", "object")
                .append("required", List.of("_id", "name", "stock"))
                .append("properties", new Document()
                        .append("_id", new Document("bsonType", "binData"))
                        .append("name", new Document("bsonType", "string"))
                        .append("stock", new Document("bsonType", "int").append("minimum", 0)));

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
