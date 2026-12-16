package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Flux;

import java.util.UUID;

/** Caso de uso: listar sucursales. */
public interface ListBranchUseCase {
    /** Todas las sucursales de todas las franquicias, sin paginar. La API no lo expone. */
    Flux<Branch> getBranches();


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
}
