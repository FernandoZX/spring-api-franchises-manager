package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Casos de uso de franquicias. Una franquicia solo cambia de nombre y no hay borrado en cascada: una
 * franquicia con sucursales no se borra.
 */
public interface FranchiseUseCase {

    /**
     * Crea la franquicia y genera su id.
     *
     * @param franchise franquicia a crear (solo se usa el nombre)
     * @return la franquicia guardada. Emite {@code FranchiseAlreadyExistsException} si el nombre ya existe
     */
    Mono<Franchise> createFranchise(Franchise franchise);

    /**
     * @param id identificador de la franquicia
     * @return la franquicia. Emite {@code FranchiseNotFoundException} si no existe
     */
    Mono<Franchise> getFranchise(UUID id);

    /** Una página de franquicias ordenadas por nombre. {@code page} empieza en 0. */
    Flux<Franchise> getFranchises(int page, int size);

    /** Todas las franquicias sin paginar. Solo para uso interno (seeders), no exponer por la API. */
    Flux<Franchise> getAllFranchises();

    /**
     * Cambia solo el nombre; el id se conserva.
     *
     * @param id   franquicia a modificar
     * @param name nombre nuevo
     * @return la franquicia actualizada. Emite {@code FranchiseNotFoundException} si no existe y
     *         {@code FranchiseAlreadyExistsException} si el nombre ya lo tiene otra
     */
    Mono<Franchise> updateName(UUID id, String name);

    /**
     * @param id franquicia a eliminar
     * @return completa al borrarla. Emite {@code ResourceHasDependentsException} si aún tiene sucursales y
     *         {@code FranchiseNotFoundException} si no existe
     */
    Mono<Void> deleteFranchise(UUID id);
}
