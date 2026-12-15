package com.fernandozx.franchisemanager.application.port.in.franchise;

import java.util.UUID;

public interface DeleteFranchiseUseCase {
    boolean deleteFranchise(UUID id);
}
