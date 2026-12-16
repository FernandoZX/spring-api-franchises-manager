package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface SpringDataProductRepository extends ReactiveMongoRepository<ProductDocument, UUID> {
    Flux<ProductDocument> findByBranchIdOrderByNameAsc(UUID branchId);
    Flux<ProductDocument> findByBranchIdOrderByNameAsc(UUID branchId, Pageable pageable);

    Mono<Boolean> existsByBranchId(UUID branchId);

    /** Usa el índice {branchId, stock desc, name} (migración _0005): sin ordenar en memoria. */
    Flux<ProductDocument> findByBranchIdOrderByStockDescNameAsc(UUID branchId);

    /** Borrado derivado que devuelve cuántos documentos eliminó (0 o 1), a diferencia de {@code deleteById}. */
    Mono<Long> removeById(UUID id);
}
