package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.franchise.*;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Casos de uso de franquicias. Aquí viven las reglas de negocio: generar el id, que solo el nombre
 * sea editable y que no se pueda borrar una franquicia que aún tiene sucursales. El almacenamiento
 * se delega en los puertos de salida.
 */
@RequiredArgsConstructor
public class FranchiseService implements FranchiseUseCase {

    private final FranchiseRepositoryPort franchiseRepositoryPort;

    /** {@inheritDoc} Genera un {@code UUID} si el id viene vacío. */
    @Override
    public Mono<Franchise> createFranchise(Franchise franchise) {
        Franchise toCreate = franchise.id() == null ? franchise.withId(UUID.randomUUID()) : franchise;
        return franchiseRepositoryPort.create(toCreate);
    }

    /** {@inheritDoc} Sin cascada: con sucursales se rechaza para no dejarlas huérfanas. */
    @Override
    public Mono<Void> deleteFranchise(UUID id) {
        // Sin cascada: con sucursales se rechaza (409) para no dejar huérfanos
        return franchiseRepositoryPort.deleteIfHasNoBranches(id)
                .switchIfEmpty(Mono.defer(() -> franchiseRepositoryPort.findById(id)
                        .flatMap(existing -> Mono.<Franchise>error(
                                new ResourceHasDependentsException("Franchise", id, "branches")))
                        .switchIfEmpty(Mono.error(() -> new FranchiseNotFoundException(id)))))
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

    /** {@inheritDoc} Actualiza solo el campo {@code name} en una única operación atómica. */
    @Override
    public Mono<Franchise> updateName(UUID id, String name) {
        return Mono.defer(() -> franchiseRepositoryPort.updateName(id, name))
                .switchIfEmpty(Mono.error(() -> new FranchiseNotFoundException(id)));
    }
}
