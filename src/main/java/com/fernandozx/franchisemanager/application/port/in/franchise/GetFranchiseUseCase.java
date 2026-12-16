package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface GetFranchiseUseCase {
    Mono<Franchise> getFranchise(UUID id);
}
