package com.fernandozx.franchisemanager.application.port.out;

import com.fernandozx.franchisemanager.domain.model.Franchise;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Puerto de salida de persistencia de franquicias. Solo operaciones de almacenamiento:
 * las reglas de negocio (existencia, qué campos cambian) viven en los casos de uso.
 */
public interface FranchiseRepositoryPort {

    /** Inserta sin reemplazar nunca; emite {@code FranchiseAlreadyExistsException} si el nombre ya existe. */
    Mono<Franchise> create(Franchise franchise);

    /** Guarda el agregado completo; emite {@code FranchiseAlreadyExistsException} si el nombre choca con otro. */
    Mono<Franchise> save(Franchise franchise);

    /** Emite vacío si no existe. */
    Mono<Franchise> findById(UUID id);

    /** Una página ordenada por nombre (orden estable entre páginas). {@code page} empieza en 0. */
    Flux<Franchise> findAll(int page, int size);

    /** Todas las franquicias sin paginar. */
    Flux<Franchise> findAll();

    /** Emite {@code true} si borró la franquicia, {@code false} si no existía. */
    Mono<Boolean> deleteById(UUID id);
}
