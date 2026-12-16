package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Flux;

import java.util.UUID;

public interface ListBranchUseCase {
    Flux<Branch> getBranches();


    /** Sucursales de una franquicia; emite {@code FranchiseNotFoundException} si la franquicia no existe. */
    Flux<Branch> getBranchesByFranchise(UUID franchiseId);

    /** Sucursales de una franquicia; emite {@code FranchiseNotFoundException} si la franquicia no existe. */
    Flux<Branch> getBranchesByFranchise(UUID franchiseId, int page, int size);
}
