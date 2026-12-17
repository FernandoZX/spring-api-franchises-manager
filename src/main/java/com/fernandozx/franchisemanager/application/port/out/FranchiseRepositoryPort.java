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

    /** Emite vacío si no existe. */
    Mono<Franchise> findById(UUID id);

    /** Una página ordenada por nombre (orden estable entre páginas). {@code page} empieza en 0. */
    Flux<Franchise> findAll(int page, int size);

    /** Todas las franquicias sin paginar. */
    Flux<Franchise> findAll();

    /**
     * Cambia solo {@code name} y devuelve la franquicia ya actualizada; vacío si no existe. Emite
     * {@code FranchiseAlreadyExistsException} si otra franquicia ya tiene ese nombre.
     */
    Mono<Franchise> updateName(UUID id, String name);

    /**
     * Suma {@code delta} (negativo para restar) a {@code branchCount} en una sola operación y devuelve la
     * franquicia ya actualizada; vacío si no existe.
     */
    Mono<Franchise> incrementBranchCount(UUID franchiseId, int delta);

    /** Borra la franquicia solo si {@code branchCount} es 0 y la devuelve; vacío si no existe o aún tiene sucursales. */
    Mono<Franchise> deleteIfHasNoBranches(UUID franchiseId);
}
