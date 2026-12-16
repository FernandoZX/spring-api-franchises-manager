package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Mono;

/** Caso de uso: crear una sucursal dentro de una franquicia. */
public interface CreateBranchUseCase {
    /**
     * Crea la sucursal. Genera su id y exige que {@code franchiseId} sea el de una franquicia existente.
     *
     * @param branch sucursal a crear: nombre y franquicia a la que pertenece
     * @return la sucursal guardada. Emite {@code FranchiseNotFoundException} si la franquicia no existe
     */
    Mono<Branch> createBranch(Branch branch);
}
