package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.branch;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Repositorio reactivo de Spring Data sobre la colección {@code branches}; lo usa solo el adaptador. */
public interface SpringDataBranchRepository extends ReactiveMongoRepository<BranchDocument, UUID> {

    /** Sucursales de la franquicia por nombre. Usa el índice sobre {@code franchiseId}. */
    Flux<BranchDocument> findByFranchiseIdOrderByNameAsc(UUID franchiseId);
    /** Una página de las sucursales de la franquicia por nombre. */
    Flux<BranchDocument> findByFranchiseIdOrderByNameAsc(UUID franchiseId, Pageable pageable);

    /** {@code true} si la franquicia tiene al menos una sucursal. */
    Mono<Boolean> existsByFranchiseId(UUID franchiseId);

    /** Borrado derivado que devuelve cuántos documentos eliminó (0 o 1), a diferencia de {@code deleteById}. */
    Mono<Long> removeById(UUID id);

}
