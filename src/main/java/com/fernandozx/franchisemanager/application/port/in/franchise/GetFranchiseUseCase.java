package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Caso de uso: consultar una franquicia por su id. */
public interface GetFranchiseUseCase {
    /**
     * @param id identificador de la franquicia
     * @return la franquicia. Emite {@code FranchiseNotFoundException} si no existe
     */
    Mono<Franchise> getFranchise(UUID id);
}
