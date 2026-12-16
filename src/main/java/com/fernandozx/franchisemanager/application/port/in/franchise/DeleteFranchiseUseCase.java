package com.fernandozx.franchisemanager.application.port.in.franchise;

import reactor.core.publisher.Mono;

import java.util.UUID;

public interface DeleteFranchiseUseCase {
    Mono<Void> deleteFranchise(UUID id);
}
