package com.fernandozx.franchisemanager.changes;

import com.fernandozx.franchisemanager.infrastructure.config.TargetSystems;
import com.mongodb.client.model.IndexOptions;
import com.mongodb.client.model.Indexes;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;

import java.util.List;

/**
 * Pasa de documentos embebidos a referencias al padre:
 * <ul>
 *   <li>branches: { _id, franchiseId (binData), name } + índice sobre franchiseId.</li>
 *   <li>products: { _id, branchId (binData), name, stock } + índice único {branchId, name}
 *       (el nombre de un producto es único dentro de su sucursal).</li>
 *   <li>franchises: elimina el antiguo array embebido {@code branches}.</li>
 * </ul>
 * No es transaccional porque hace operaciones de esquema (DDL).
 */
@TargetSystem(id = TargetSystems.MONGODB_TARGET_SYSTEM)
@Change(id = "add-parent-references", author = "fernandozx", transactional = false)
public class _0004__AddParentReferences {

    private static final String FRANCHISES = "franchises";
    private static final String BRANCHES = "branches";
    private static final String PRODUCTS = "products";

    static final String BRANCHES_FRANCHISE_INDEX = "franchiseId_1";
    static final String PRODUCTS_BRANCH_NAME_INDEX = "branchId_1_name_1";

    /**
     * Exige {@code franchiseId} en sucursales y {@code branchId} en productos, crea sus índices y elimina
     * el array {@code branches} que antes llevaban embebido las franquicias.
     */
    @Apply
    public void apply(MongoTemplate mongoTemplate) {
        setValidator(mongoTemplate, BRANCHES, new Document("bsonType", "object")
                .append("required", List.of("_id", "franchiseId", "name"))
                .append("properties", new Document()
                        .append("_id", binData())
                        .append("franchiseId", binData())
                        .append("name", string())));

        setValidator(mongoTemplate, PRODUCTS, new Document("bsonType", "object")
                .append("required", List.of("_id", "branchId", "name", "stock"))
                .append("properties", new Document()
                        .append("_id", binData())
                        .append("branchId", binData())
                        .append("name", string())
                        .append("stock", new Document("bsonType", "int").append("minimum", 0))));

        mongoTemplate.getCollection(BRANCHES).createIndex(
                Indexes.ascending("franchiseId"),
                new IndexOptions().name(BRANCHES_FRANCHISE_INDEX));

        mongoTemplate.getCollection(PRODUCTS).createIndex(
                Indexes.ascending("branchId", "name"),
                new IndexOptions().name(PRODUCTS_BRANCH_NAME_INDEX).unique(true));

        mongoTemplate.getCollection(FRANCHISES).updateMany(
                new Document("branches", new Document("$exists", true)),
                new Document("$unset", new Document("branches", "")));
    }

    /** Quita los índices y vuelve a los validadores de _0002 y _0003. El array embebido eliminado no se restaura. */
    @Rollback
    public void rollback(MongoTemplate mongoTemplate) {
        // Vuelve a los validadores de _0002 y _0003; el array embebido eliminado no se restaura
        dropIndexIfExists(mongoTemplate, PRODUCTS, PRODUCTS_BRANCH_NAME_INDEX);
        dropIndexIfExists(mongoTemplate, BRANCHES, BRANCHES_FRANCHISE_INDEX);

        setValidator(mongoTemplate, BRANCHES, new Document("bsonType", "object")
                .append("required", List.of("_id", "name"))
                .append("properties", new Document()
                        .append("_id", binData())
                        .append("name", string())));

        setValidator(mongoTemplate, PRODUCTS, new Document("bsonType", "object")
                .append("required", List.of("_id", "name", "stock"))
                .append("properties", new Document()
                        .append("_id", binData())
                        .append("name", string())
                        .append("stock", new Document("bsonType", "int").append("minimum", 0))));
    }

    /** Reemplaza el validador {@code $jsonSchema} de la colección con {@code collMod}. */
    private static void setValidator(MongoTemplate mongoTemplate, String collection, Document schema) {
        mongoTemplate.getDb().runCommand(new Document("collMod", collection)
                .append("validator", new Document("$jsonSchema", schema)));
    }

    /** Borra el índice solo si existe, para que el rollback se pueda repetir. */
    private static void dropIndexIfExists(MongoTemplate mongoTemplate, String collection, String index) {
        for (Document existing : mongoTemplate.getCollection(collection).listIndexes()) {
            if (index.equals(existing.getString("name"))) {
                mongoTemplate.getCollection(collection).dropIndex(index);
                return;
            }
        }
    }

    /** Fragmento de esquema para un campo UUID guardado como binario. */
    private static Document binData() {
        return new Document("bsonType", "binData");
    }

    /** Fragmento de esquema para un campo de texto. */
    private static Document string() {
        return new Document("bsonType", "string");
    }
}
