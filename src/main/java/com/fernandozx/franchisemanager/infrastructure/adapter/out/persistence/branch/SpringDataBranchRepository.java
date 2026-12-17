package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.branch;

import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import reactor.core.publisher.Flux;

import java.util.UUID;

/** Repositorio reactivo de Spring Data sobre la colección {@code branches}; lo usa solo el adaptador. */
public interface SpringDataBranchRepository extends ReactiveMongoRepository<BranchDocument, UUID> {

    /** Sucursales de la franquicia por nombre. Usa el índice sobre {@code franchiseId}. */
    Flux<BranchDocument> findByFranchiseIdOrderByNameAsc(UUID franchiseId);
    /** Una página de las sucursales de la franquicia; el orden lo define el {@code Pageable} del adaptador. */
    Flux<BranchDocument> findByFranchiseId(UUID franchiseId, Pageable pageable);



}
