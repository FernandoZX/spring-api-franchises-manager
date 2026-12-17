package com.fernandozx.franchisemanager.changes;

import com.fernandozx.franchisemanager.infrastructure.config.TargetSystems;
import com.mongodb.client.MongoCollection;
import io.flamingock.api.annotations.Apply;
import io.flamingock.api.annotations.Change;
import io.flamingock.api.annotations.Rollback;
import io.flamingock.api.annotations.TargetSystem;
import org.bson.Document;
import org.springframework.data.mongodb.core.MongoTemplate;

/**
 * Contadores de hijos: {@code branches.productCount} y {@code franchises.branchCount}. Permiten saber si
 * un padre tiene hijos sin consultar la otra colección. Se calculan una vez con los datos existentes; a
 * partir de ahí los mantienen las operaciones de crear y borrar. No es transaccional: los {@code $set}
 * son idempotentes, así que repetir la migración deja los mismos valores.
 */
@TargetSystem(id = TargetSystems.MONGODB_TARGET_SYSTEM)
@Change(id = "add-children-counters", author = "fernandozx", transactional = false)
public class _0006__AddChildrenCounters {

    private static final String FRANCHISES = "franchises";
    private static final String BRANCHES = "branches";
    private static final String PRODUCTS = "products";

    /** Cuenta los productos de cada sucursal y las sucursales de cada franquicia, y guarda el total. */
    @Apply
    public void apply(MongoTemplate mongoTemplate) {
        MongoCollection<Document> franchises = mongoTemplate.getCollection(FRANCHISES);
        MongoCollection<Document> branches = mongoTemplate.getCollection(BRANCHES);
        MongoCollection<Document> products = mongoTemplate.getCollection(PRODUCTS);

        for (Document branch : branches.find()) {
            long productCount = products.countDocuments(new Document("branchId", branch.get("_id")));
            branches.updateOne(new Document("_id", branch.get("_id")),
                    new Document("$set", new Document("productCount", productCount)));
        }
        for (Document franchise : franchises.find()) {
            long branchCount = branches.countDocuments(new Document("franchiseId", franchise.get("_id")));
            franchises.updateOne(new Document("_id", franchise.get("_id")),
                    new Document("$set", new Document("branchCount", branchCount)));
        }
    }

    /** Quita ambos contadores de todos los documentos. */
    @Rollback
    public void rollback(MongoTemplate mongoTemplate) {
        mongoTemplate.getCollection(BRANCHES).updateMany(new Document(),
                new Document("$unset", new Document("productCount", "")));
        mongoTemplate.getCollection(FRANCHISES).updateMany(new Document(),
                new Document("$unset", new Document("branchCount", "")));
    }
}
