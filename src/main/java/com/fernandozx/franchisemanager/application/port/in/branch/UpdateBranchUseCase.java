package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface UpdateBranchUseCase {
    Mono<Branch> updateBranch(UUID branchId, Branch branch);
}
