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
 * Índice {branchId: 1, stock: -1, name: 1} para listar los productos de una sucursal de mayor a menor
 * stock: la consulta lee el índice ya ordenado, sin ordenar en memoria. El primer producto de cada
 * sucursal es el de más stock. No es transaccional porque solo hace operaciones de esquema (DDL).
 */
@TargetSystem(id = TargetSystems.MONGODB_TARGET_SYSTEM)
@Change(id = "add-products-stock-index", author = "fernandozx", transactional = false)
public class _0005__AddProductsStockIndex {

    private static final String PRODUCTS = "products";
    static final String INDEX = "branchId_1_stock_-1_name_1";

    /** Crea el índice compuesto sobre {@code products}. */
    @Apply
    public void apply(MongoTemplate mongoTemplate) {
        mongoTemplate.getCollection(PRODUCTS).createIndex(
                Indexes.compoundIndex(Indexes.ascending("branchId"), Indexes.descending("stock"), Indexes.ascending("name")),
                new IndexOptions().name(INDEX));
    }

    /** Elimina el índice si existe. */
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
