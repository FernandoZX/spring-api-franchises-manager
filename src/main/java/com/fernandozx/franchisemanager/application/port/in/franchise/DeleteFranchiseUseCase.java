package com.fernandozx.franchisemanager.application.port.in.franchise;

import reactor.core.publisher.Mono;

import java.util.UUID;

/** Caso de uso: eliminar una franquicia. No hay borrado en cascada: una franquicia con sucursales no se borra. */
public interface DeleteFranchiseUseCase {
    /**
     * @param id franquicia a eliminar
     * @return completa al borrarla. Emite {@code ResourceHasDependentsException} si aún tiene sucursales y
     *         {@code FranchiseNotFoundException} si no existe
     */
    Mono<Void> deleteFranchise(UUID id);
}
