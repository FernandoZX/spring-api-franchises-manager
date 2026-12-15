package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;

import java.util.UUID;

public interface UpdateFranchiseUseCase {
    Franchise updateFranchise(UUID id, Franchise franchise);
}
