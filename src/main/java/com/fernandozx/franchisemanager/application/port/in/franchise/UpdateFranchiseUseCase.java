package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;

import reactor.core.publisher.Mono;

import java.util.UUID;

public interface UpdateFranchiseUseCase {
    Mono<Franchise> updateFranchise(UUID id, Franchise franchise);
}
