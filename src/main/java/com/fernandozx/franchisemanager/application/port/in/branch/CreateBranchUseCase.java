package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Mono;

public interface CreateBranchUseCase {
    Mono<Branch> createBranch(Branch branch);
}
