package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;

import java.util.List;

public interface ListFranchiseUseCase {
    List<Franchise> getFranchises();
}
