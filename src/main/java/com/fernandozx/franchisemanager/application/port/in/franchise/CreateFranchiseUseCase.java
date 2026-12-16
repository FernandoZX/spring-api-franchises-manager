package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;
import reactor.core.publisher.Mono;

/** Caso de uso: crear una franquicia. */
public interface CreateFranchiseUseCase {
    /**
     * Crea la franquicia y genera su id.
     *
     * @param franchise franquicia a crear (solo se usa el nombre)
     * @return la franquicia guardada. Emite {@code FranchiseAlreadyExistsException} si el nombre ya existe
     */
    Mono<Franchise> createFranchise(Franchise franchise);
}
