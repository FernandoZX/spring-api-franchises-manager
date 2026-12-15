package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;

public interface CreateFranchiseUseCase {
    Franchise createFranchise(Franchise franchise);
}
