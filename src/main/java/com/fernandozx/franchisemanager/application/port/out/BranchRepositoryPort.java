package com.fernandozx.franchisemanager.application.port.out;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Puerto de salida de persistencia de sucursales. Solo operaciones de almacenamiento: las reglas de
 * negocio (que exista la franquicia, qué se puede borrar) viven en los casos de uso.
 */
public interface BranchRepositoryPort {
    /** Inserta sin reemplazar nunca un documento existente. */
    Mono<Branch> create(Branch branch);
    /** Todas las sucursales de la franquicia, ordenadas por nombre. */
    Flux<Branch> findByFranchiseId(UUID franchiseId);
    /** Una página de las sucursales de la franquicia ordenadas por nombre. {@code page} empieza en 0. */
    Flux<Branch> findByFranchiseId(UUID franchiseId, int page, int size);


    /** Emite vacío si no existe. */
    Mono<Branch> findById(UUID id);
    /**
     * Cambia solo {@code name} y devuelve la sucursal ya actualizada; vacío si no existe. Emite
     * {@code BranchAlreadyExistsException} si otra sucursal de la misma franquicia ya tiene ese nombre.
     */
    Mono<Branch> updateName(UUID id, String name);

    /**
     * Suma {@code delta} (negativo para restar) a {@code productCount} en una sola operación y devuelve la
     * sucursal ya actualizada; vacío si no existe.
     */
    Mono<Branch> incrementProductCount(UUID branchId, int delta);

    /** Borra la sucursal solo si {@code productCount} es 0 y la devuelve; vacío si no existe o aún tiene productos. */
    Mono<Branch> deleteIfHasNoProducts(UUID branchId);
}
