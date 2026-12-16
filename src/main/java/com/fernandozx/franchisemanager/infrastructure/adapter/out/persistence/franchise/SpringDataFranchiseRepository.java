package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.franchise;

import org.springframework.data.mongodb.repository.ReactiveMongoRepository;
import org.springframework.data.domain.Pageable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Repositorio reactivo de Spring Data sobre la colección {@code franchises}; lo usa solo el adaptador. */
public interface SpringDataFranchiseRepository extends ReactiveMongoRepository<FranchiseDocument, UUID> {


    /** Consulta derivada sin filtro: "findAll(Pageable)" no es válido en repositorios reactivos. */
    Flux<FranchiseDocument> findAllBy(Pageable pageable);

    /** Borrado derivado que devuelve cuántos documentos eliminó (0 o 1), a diferencia de {@code deleteById}. */

    Mono<Long> removeById(UUID id);
}
