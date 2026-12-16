package com.fernandozx.franchisemanager.application.port.in.franchise;

import com.fernandozx.franchisemanager.domain.model.Franchise;
import reactor.core.publisher.Flux;

public interface ListFranchiseUseCase {
    Flux<Franchise> getFranchises();
}
