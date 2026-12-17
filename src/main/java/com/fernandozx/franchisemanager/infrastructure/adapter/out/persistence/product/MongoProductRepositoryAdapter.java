package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Product;
import com.fernandozx.franchisemanager.domain.model.TopProductRow;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.aggregation.Aggregation;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.stereotype.Repository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.UUID;

/**
 * Adaptador de persistencia de productos sobre MongoDB reactivo. Traduce el error de clave duplicada del
 * índice único {@code {branchId, name}} a {@code ProductAlreadyExistsException}.
 */
@Repository
@RequiredArgsConstructor
public class MongoProductRepositoryAdapter implements ProductRepositoryPort {

    private final SpringDataProductRepository springDataProductRepository;
    private final ProductPersistenceMapper productPersistenceMapper;
    private final ReactiveMongoTemplate mongoTemplate;

    @Override
    public Mono<Product> create(Product product) {
        // insert (no save): crear nunca debe reemplazar un documento existente
        return springDataProductRepository.insert(productPersistenceMapper.toDocument(product))
                .map(productPersistenceMapper::toDomain)
                .onErrorMap(DuplicateKeyException.class, ex -> alreadyExists(product));
    }

    @Override
    public Flux<Product> findByBranchId(UUID branchId, int page, int size) {
        // El orden se define solo aquí: por nombre y, a igualdad, por id (estable entre páginas)
        Pageable pageable = PageRequest.of(page, size, Sort.by("name").and(Sort.by("_id")));
        return springDataProductRepository.findByBranchId(branchId, pageable)
                .map(productPersistenceMapper::toDomain);
    }


    @Override
    public Mono<Product> findById(UUID id) {
        return springDataProductRepository.findById(id)
                .map(productPersistenceMapper::toDomain);
    }

    @Override
    public Mono<Product> updateName(UUID id, String name) {
        return mongoTemplate.findAndModify(
                        Query.query(Criteria.where("_id").is(id)),
                        new Update().set("name", name),
                        FindAndModifyOptions.options().returnNew(true),
                        ProductDocument.class)
                .map(productPersistenceMapper::toDomain)
                .onErrorMap(DuplicateKeyException.class, ex -> new ProductAlreadyExistsException(
                        "Product with name '" + name + "' already exists in its branch"));
    }

    @Override
    public Mono<Product> updateStock(UUID id, int stock) {
        return mongoTemplate.findAndModify(
                        Query.query(Criteria.where("_id").is(id)),
                        new Update().set("stock", stock),
                        FindAndModifyOptions.options().returnNew(true),
                        ProductDocument.class)
                .map(productPersistenceMapper::toDomain);
    }

    @Override
    public Flux<TopProductRow> findTopProductPerBranch(Collection<UUID> branchIds) {
        Aggregation aggregation = Aggregation.newAggregation(
                Aggregation.match(Criteria.where("branchId").in(branchIds)),
                Aggregation.sort(Sort.by(Sort.Order.asc("branchId"), Sort.Order.desc("stock"), Sort.Order.asc("name"))),
                Aggregation.group("branchId")
                        .first("_id").as("productId")
                        .first("name").as("productName")
                        .first("stock").as("stock"));
        return mongoTemplate.aggregate(aggregation, ProductDocument.class, TopProductDocument.class)
                .map(row -> new TopProductRow(row.branchId(), row.productId(), row.productName(), row.stock()));
    }

    @Override
    public Mono<Product> deleteById(UUID id) {
        return mongoTemplate.findAndRemove(Query.query(Criteria.where("_id").is(id)), ProductDocument.class)
                .map(productPersistenceMapper::toDomain);
    }

    /** Excepción de dominio para un nombre repetido; el índice único es {@code {branchId, name}}, así que el duplicado es por sucursal y no global. */
    private ProductAlreadyExistsException alreadyExists(Product product) {
        return new ProductAlreadyExistsException("Product with name '" + product.name()
                + "' already exists in branch " + product.branchId());
    }
}
