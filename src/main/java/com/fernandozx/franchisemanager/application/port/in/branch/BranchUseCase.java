package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Casos de uso de sucursales. Una sucursal siempre cuelga de una franquicia existente, solo cambia de
 * nombre y no hay borrado en cascada: una sucursal con productos no se borra.
 */
public interface BranchUseCase {

    /**
     * Crea la sucursal. Genera su id y exige que {@code franchiseId} sea el de una franquicia existente.
     *
     * @param branch sucursal a crear: nombre y franquicia a la que pertenece
     * @return la sucursal guardada. Emite {@code FranchiseNotFoundException} si la franquicia no existe y
     *         {@code BranchAlreadyExistsException} si ya hay otra con ese nombre en la franquicia
     */
    Mono<Branch> createBranch(Branch branch);

    /**
     * @param id identificador de la sucursal
     * @return la sucursal. Emite {@code BranchNotFoundException} si no existe
     */
    Mono<Branch> getBranch(UUID id);

    /** Sucursales de una franquicia; emite {@code FranchiseNotFoundException} si la franquicia no existe. */
    Flux<Branch> getBranchesByFranchise(UUID franchiseId);

    /**
     * Una página de las sucursales de una franquicia, ordenadas por nombre.
     *
     * @param franchiseId franquicia dueña de las sucursales
     * @param page        número de página, empezando en 0
     * @param size        sucursales por página
     * @return la página (vacía si no hay datos). Emite {@code FranchiseNotFoundException} si la franquicia no existe
     */
    Flux<Branch> getBranchesByFranchise(UUID franchiseId, int page, int size);

    /**
     * Cambia solo el nombre; el id y la franquicia se conservan.
     *
     * @param id   sucursal a modificar
     * @param name nombre nuevo
     * @return la sucursal actualizada. Emite {@code BranchNotFoundException} si no existe y
     *         {@code BranchAlreadyExistsException} si el nombre choca con otra sucursal de la franquicia
     */
    Mono<Branch> updateName(UUID id, String name);

    /** Emite {@code ResourceHasDependentsException} si la sucursal aún tiene productos. */
    Mono<Void> deleteBranch(UUID id);

}
