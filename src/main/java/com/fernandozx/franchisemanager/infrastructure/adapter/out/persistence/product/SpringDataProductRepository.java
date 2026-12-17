package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

import java.util.UUID;

/** Repositorio reactivo de Spring Data sobre la colección {@code products}; lo usa solo el adaptador. */
public interface SpringDataProductRepository extends ReactiveMongoRepository<ProductDocument, UUID> {
    /** Una página de los productos de la sucursal; el orden lo define el {@code Pageable} del adaptador. */
    Flux<ProductDocument> findByBranchId(UUID branchId, Pageable pageable);

    /** Usa el índice {branchId, stock desc, name} (migración _0005): sin ordenar en memoria. */
    Flux<ProductDocument> findByBranchIdOrderByStockDescNameAsc(UUID branchId);

}
