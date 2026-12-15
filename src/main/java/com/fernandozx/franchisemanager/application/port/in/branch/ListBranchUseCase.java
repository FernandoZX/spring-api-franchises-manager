package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;

import java.util.List;

public interface ListBranchUseCase {
    List<Branch> getBranches();
}
