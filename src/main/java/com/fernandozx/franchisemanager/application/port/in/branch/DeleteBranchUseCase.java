package com.fernandozx.franchisemanager.application.port.in.branch;

import reactor.core.publisher.Mono;

import java.util.UUID;

/** Caso de uso: eliminar una sucursal. No hay borrado en cascada: una sucursal con productos no se borra. */
public interface DeleteBranchUseCase {

    /** Emite {@code ResourceHasDependentsException} si la sucursal aún tiene productos. */
    Mono<Void> deleteBranch(UUID id);

    /** Como {@link #deleteBranch}, pero exige que la sucursal pertenezca a la franquicia. */
    Mono<Void> deleteBranchFromFranchise(UUID franchiseId, UUID branchId);
}
