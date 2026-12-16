package com.fernandozx.franchisemanager.application.port.in.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface GetBranchUseCase {
    Mono<Branch> getBranch(UUID id);
}
