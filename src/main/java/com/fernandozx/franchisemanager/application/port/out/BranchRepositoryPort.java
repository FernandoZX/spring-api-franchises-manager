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
    /** Guarda la sucursal: inserta si es nueva o reemplaza la existente. */
    Mono<Branch> save(Branch branch);
    /** Todas las sucursales, sin paginar. */
    Flux<Branch> findAll();
    /** Todas las sucursales de la franquicia, ordenadas por nombre. */
    Flux<Branch> findByFranchiseId(UUID franchiseId);
    /** Una página de las sucursales de la franquicia ordenadas por nombre. {@code page} empieza en 0. */
    Flux<Branch> findByFranchiseId(UUID franchiseId, int page, int size);

    /** {@code true} si la franquicia tiene al menos una sucursal. */
    Mono<Boolean> existsByFranchiseId(UUID franchiseId);
    /** Emite vacío si no existe. */
    Mono<Branch> findById(UUID id);
    /** Emite {@code true} si borró la sucursal, {@code false} si no existía. */
    Mono<Boolean> delete(UUID id);
}
