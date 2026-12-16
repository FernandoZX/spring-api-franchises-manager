package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import com.fernandozx.franchisemanager.domain.model.Branch;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface SpringDataProductRepository extends ReactiveMongoRepository<ProductDocument, UUID> {

    Flux<ProductDocument> findByBranchIdOrderByNameAsc(UUID branchId);

    Mono<Boolean> existsByBranchId(UUID branchId);

    /** Usa el índice {branchId, stock desc} (migración _0005). */
    Mono<ProductDocument> findFirstByBranchIdOrderByStockDescNameAsc(UUID branchId);

    /** Borrado derivado que devuelve cuántos documentos eliminó (0 o 1), a diferencia de {@code deleteById}. */
    Mono<Long> removeById(UUID id);
}
