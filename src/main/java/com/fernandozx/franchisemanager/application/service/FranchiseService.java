package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.franchise.*;
import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RequiredArgsConstructor
public class FranchiseService implements CreateFranchiseUseCase, UpdateFranchiseUseCase,
                                         ListFranchiseUseCase, GetFranchiseUseCase, DeleteFranchiseUseCase {

    private final FranchiseRepositoryPort franchiseRepositoryPort;
    private final BranchRepositoryPort branchRepositoryPort;

    @Override
    public Mono<Franchise> createFranchise(Franchise franchise) {
        if (franchise.getId() == null) {
            franchise.setId(UUID.randomUUID());
        }
        return franchiseRepositoryPort.create(franchise);
    }

    @Override
    public Mono<Void> deleteFranchise(UUID id) {
        // Sin cascada: con sucursales se rechaza (409) para no dejar huérfanos
        return Mono.defer(() -> branchRepositoryPort.existsByFranchiseId(id))
                .flatMap(hasBranches -> hasBranches
                        ? Mono.<Boolean>error(new ResourceHasDependentsException("Franchise", id, "branches"))
                        : franchiseRepositoryPort.deleteById(id))
                .filter(Boolean::booleanValue)
                .switchIfEmpty(Mono.error(() -> new FranchiseNotFoundException(id)))
                .then();
    }

    @Override
    public Mono<Franchise> getFranchise(UUID id) {
        return franchiseRepositoryPort.findById(id)
                .switchIfEmpty(Mono.error(() -> new FranchiseNotFoundException(id)));
    }

    @Override
    public Flux<Franchise> getFranchises(int page, int size) {
        return franchiseRepositoryPort.findAll(page, size);
    }

    @Override
    public Flux<Franchise> getAllFranchises() {
        return franchiseRepositoryPort.findAll();
    }

    @Override
    public Mono<Franchise> updateFranchise(UUID id, Franchise changes) {
        // Solo el nombre es editable: el id se conserva de lo persistido
        return getFranchise(id)
                .map(existing -> Franchise.builder()
                        .id(existing.getId())
                        .name(changes.getName())
                        .build())
                .flatMap(franchiseRepositoryPort::save);
    }
}
