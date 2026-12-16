package com.fernandozx.franchisemanager.application.port.out;

import com.fernandozx.franchisemanager.domain.model.Branch;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface BranchRepositoryPort {
    Mono<Branch> create(Branch branch);
    Mono<Branch> save(Branch branch);
    Flux<Branch> findAll();
    Flux<Branch> findByFranchiseId(UUID franchiseId);
    Flux<Branch> findByFranchiseId(UUID franchiseId, int page, int size);

    Mono<Boolean> existsByFranchiseId(UUID franchiseId);
    Mono<Branch> findById(UUID id);
    Mono<Boolean> delete(UUID id);
}
