package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Caso de uso: renombrar una sucursal. */
public interface UpdateBranchUseCase {
    /**
     * Cambia solo el nombre; el id y la franquicia se conservan.
     *
     * @param branchId sucursal a modificar
     * @param branch   cambios: solo se usa {@code name}
     * @return la sucursal actualizada. Emite {@code BranchNotFoundException} si no existe
     */
    Mono<Branch> updateBranch(UUID branchId, Branch branch);
}
