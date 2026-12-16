package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Caso de uso: consultar una sucursal por su id. */
public interface GetBranchUseCase {
    /**
     * @param id identificador de la sucursal
     * @return la sucursal. Emite {@code BranchNotFoundException} si no existe
     */
    Mono<Branch> getBranch(UUID id);
}
