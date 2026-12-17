package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.branch.*;
import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.TransactionRunner;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Casos de uso de sucursales. Reglas de negocio: una sucursal solo cuelga de una franquicia que existe,
 * solo su nombre es editable y no se puede borrar una sucursal que aún tiene productos.
 */
@RequiredArgsConstructor
public class BranchService implements BranchUseCase {

    private final BranchRepositoryPort branchRepositoryPort;
    private final FranchiseRepositoryPort franchiseRepositoryPort;
    private final TransactionRunner transactionRunner;

    /** {@inheritDoc} Genera un {@code UUID} si el id viene vacío y verifica antes la franquicia. */
    @Override
    public Mono<Branch> createBranch(Branch branch) {
        Branch toCreate = branch.withId(UUID.randomUUID());
        return transactionRunner.inTransaction(() ->
                franchiseRepositoryPort.incrementBranchCount(toCreate.franchiseId(), 1)
                        .switchIfEmpty(Mono.error(() -> new FranchiseNotFoundException(toCreate.franchiseId())))
                        .then(Mono.defer(() -> branchRepositoryPort.create(toCreate))));
    }

    /** {@inheritDoc} Sin cascada: con productos se rechaza para no dejarlos huérfanos. */
    @Override
    public Mono<Void> deleteBranch(UUID id) {
        // Sin cascada: con productos se rechaza (409) para no dejar huérfanos
        return transactionRunner.inTransaction(() ->
                branchRepositoryPort.deleteIfHasNoProducts(id)
                        .switchIfEmpty(Mono.defer(() -> branchRepositoryPort.findById(id)
                                .flatMap(existing -> Mono.<Branch>error(
                                        new ResourceHasDependentsException("Branch", id, "products")))
                                .switchIfEmpty(Mono.error(() -> new BranchNotFoundException(id)))))
                        .flatMap(deleted -> franchiseRepositoryPort.incrementBranchCount(deleted.franchiseId(), -1)))
                .then();
    }

    @Override
    public Mono<Branch> getBranch(UUID id) {
        return branchRepositoryPort.findById(id)
                .switchIfEmpty(Mono.error(() -> new BranchNotFoundException(id)));
    }

    /** {@inheritDoc} Distingue una franquicia sin sucursales (vacío) de una inexistente (error). */
    @Override
    public Flux<Branch> getBranchesByFranchise(UUID franchiseId) {
        // Distingue "franquicia sin sucursales" (vacío) de "franquicia inexistente" (404)
        return requireFranchise(franchiseId)
                .thenMany(Flux.defer(() -> branchRepositoryPort.findByFranchiseId(franchiseId)));
    }

    /** {@inheritDoc} Distingue una franquicia sin sucursales (vacío) de una inexistente (error). */
    @Override
    public Flux<Branch> getBranchesByFranchise(UUID franchiseId, int page, int size) {
        // Distingue "franquicia sin sucursales" (vacío) de "franquicia inexistente" (404)
        return requireFranchise(franchiseId)
                .thenMany(Flux.defer(() -> branchRepositoryPort.findByFranchiseId(franchiseId, page, size)));
    }

    /** {@inheritDoc} Actualiza solo el campo {@code name} en una única operación atómica. */
    @Override
    public Mono<Branch> updateName(UUID id, String name) {
        return Mono.defer(() -> branchRepositoryPort.updateName(id, name))
                .switchIfEmpty(Mono.error(() -> new BranchNotFoundException(id)));
    }

    /** Devuelve la franquicia o emite {@code FranchiseNotFoundException}. */
    private Mono<Franchise> requireFranchise(UUID franchiseId) {
        return Mono.defer(() -> franchiseRepositoryPort.findById(franchiseId))
                .switchIfEmpty(Mono.error(() -> new FranchiseNotFoundException(franchiseId)));
    }
}
