package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Repositorio reactivo de Spring Data sobre la colección {@code products}; lo usa solo el adaptador. */
public interface SpringDataProductRepository extends ReactiveMongoRepository<ProductDocument, UUID> {
    /** Productos de la sucursal por nombre. */
    Flux<ProductDocument> findByBranchIdOrderByNameAsc(UUID branchId);
    /** Una página de los productos de la sucursal por nombre. */
    Flux<ProductDocument> findByBranchIdOrderByNameAsc(UUID branchId, Pageable pageable);

    /** {@code true} si la sucursal tiene al menos un producto. */
    Mono<Boolean> existsByBranchId(UUID branchId);

    /** Usa el índice {branchId, stock desc, name} (migración _0005): sin ordenar en memoria. */
    Flux<ProductDocument> findByBranchIdOrderByStockDescNameAsc(UUID branchId);

    /** Borrado derivado que devuelve cuántos documentos eliminó (0 o 1), a diferencia de {@code deleteById}. */
    Mono<Long> removeById(UUID id);
}
