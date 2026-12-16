package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.franchise;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface SpringDataFranchiseRepository extends ReactiveMongoRepository<FranchiseDocument, UUID> {

    /** Borrado derivado que devuelve cuántos documentos eliminó (0 o 1), a diferencia de {@code deleteById}. */
    Mono<Long> removeById(UUID id);
}
