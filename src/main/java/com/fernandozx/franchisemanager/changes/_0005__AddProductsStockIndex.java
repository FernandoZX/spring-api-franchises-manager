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

/**
 * Índice {branchId: 1, stock: -1, name: 1} para "producto con más stock por sucursal":
 * la consulta se resuelve leyendo la primera entrada del índice, sin ordenar en memoria.
 * Not transactional because it only performs schema (DDL) operations.
 */
@TargetSystem(id = TargetSystems.MONGODB_TARGET_SYSTEM)
@Change(id = "add-products-stock-index", author = "fernandozx", transactional = false)
public class _0005__AddProductsStockIndex {

    private static final String PRODUCTS = "products";
    static final String INDEX = "branchId_1_stock_-1_name_1";

    @Apply
    public void apply(MongoTemplate mongoTemplate) {
        mongoTemplate.getCollection(PRODUCTS).createIndex(
                Indexes.compoundIndex(Indexes.ascending("branchId"), Indexes.descending("stock"), Indexes.ascending("name")),
                new IndexOptions().name(INDEX));
    }

    @Rollback
    public void rollback(MongoTemplate mongoTemplate) {
        for (Document existing : mongoTemplate.getCollection(PRODUCTS).listIndexes()) {
            if (INDEX.equals(existing.getString("name"))) {
                mongoTemplate.getCollection(PRODUCTS).dropIndex(INDEX);
                return;
            }
        }
    }
}
