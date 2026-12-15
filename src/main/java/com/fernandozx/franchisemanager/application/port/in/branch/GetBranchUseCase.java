package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;

import java.util.UUID;

public interface GetBranchUseCase {
    Branch getBranch(UUID id);
}
