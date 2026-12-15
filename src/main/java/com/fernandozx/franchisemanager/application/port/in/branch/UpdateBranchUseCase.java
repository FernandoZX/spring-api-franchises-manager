package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;

import java.util.UUID;

public interface UpdateBranchUseCase {
    Branch updateBranch(UUID branchId, Branch branch);
}
