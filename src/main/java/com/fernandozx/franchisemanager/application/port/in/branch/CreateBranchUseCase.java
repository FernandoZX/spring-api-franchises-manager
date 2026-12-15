package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;

public interface CreateBranchUseCase {
    Branch createBranch(Branch branch);
}
