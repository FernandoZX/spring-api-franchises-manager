package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;

import reactor.core.publisher.Mono;

import java.util.UUID;

/** Caso de uso: renombrar una franquicia. */
public interface UpdateFranchiseUseCase {
    /**
     * Cambia solo el nombre; el id se conserva.
     *
     * @param id        franquicia a modificar
     * @param franchise cambios: solo se usa {@code name}
     * @return la franquicia actualizada. Emite {@code FranchiseNotFoundException} si no existe y
     *         {@code FranchiseAlreadyExistsException} si el nombre ya lo tiene otra
     */
    Mono<Franchise> updateFranchise(UUID id, Franchise franchise);
}
