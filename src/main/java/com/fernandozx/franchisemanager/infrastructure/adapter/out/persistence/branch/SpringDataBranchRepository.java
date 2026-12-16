package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.branch;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface SpringDataBranchRepository extends ReactiveMongoRepository<BranchDocument, UUID> {

    Flux<BranchDocument> findByFranchiseIdOrderByNameAsc(UUID franchiseId);
    Flux<BranchDocument> findByFranchiseIdOrderByNameAsc(UUID franchiseId, Pageable pageable);

    Mono<Boolean> existsByFranchiseId(UUID franchiseId);

    /** Borrado derivado que devuelve cuántos documentos eliminó (0 o 1), a diferencia de {@code deleteById}. */
    Mono<Long> removeById(UUID id);

}
