package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.branch.*;
import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import com.fernandozx.franchisemanager.domain.exception.ResourceNotAssociatedException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RequiredArgsConstructor
public class BranchService implements CreateBranchUseCase, UpdateBranchUseCase, DeleteBranchUseCase, GetBranchUseCase, ListBranchUseCase {

    private final BranchRepositoryPort branchRepositoryPort;
    private final FranchiseRepositoryPort franchiseRepositoryPort;
    private final ProductRepositoryPort productRepositoryPort;

    @Override
    public Mono<Branch> createBranch(Branch branch) {
        if (branch.getId() == null) {
            branch.setId(UUID.randomUUID());
        }
        // La sucursal solo puede colgar de una franquicia existente
        return requireFranchise(branch.getFranchiseId())
                .then(Mono.defer(() -> branchRepositoryPort.create(branch)));
    }

    @Override
    public Mono<Void> deleteBranch(UUID id) {
        // Sin cascada: con productos se rechaza (409) para no dejar huérfanos
        return Mono.defer(() -> productRepositoryPort.existsByBranchId(id))
                .flatMap(hasProducts -> hasProducts
                        ? Mono.<Boolean>error(new ResourceHasDependentsException("Branch", id, "products"))
                        : branchRepositoryPort.delete(id))
                .filter(Boolean::booleanValue)
                .switchIfEmpty(Mono.error(() -> new BranchNotFoundException(id)))
                .then();
    }

    @Override
    public Mono<Void> deleteBranchFromFranchise(UUID franchiseId, UUID branchId) {
        return getBranch(branchId)
                .flatMap(branch -> franchiseId.equals(branch.getFranchiseId())
                        ? deleteBranch(branchId)
                        : Mono.error(new ResourceNotAssociatedException("Branch", branchId, "franchise", franchiseId)));
    }

    @Override
    public Mono<Branch> getBranch(UUID id) {
        return branchRepositoryPort.findById(id)
                .switchIfEmpty(Mono.error(() -> new BranchNotFoundException(id)));
    }

    @Override
    public Flux<Branch> getBranches() {
        return branchRepositoryPort.findAll();
    }

    @Override
    public Flux<Branch> getBranchesByFranchise(UUID franchiseId) {
        // Distingue "franquicia sin sucursales" (vacío) de "franquicia inexistente" (404)
        return requireFranchise(franchiseId)
                .thenMany(Flux.defer(() -> branchRepositoryPort.findByFranchiseId(franchiseId)));
    }

    @Override
    public Flux<Branch> getBranchesByFranchise(UUID franchiseId, int page, int size) {
        // Distingue "franquicia sin sucursales" (vacío) de "franquicia inexistente" (404)
        return requireFranchise(franchiseId)
                .thenMany(Flux.defer(() -> branchRepositoryPort.findByFranchiseId(franchiseId, page,size)));
    }

    @Override
    public Mono<Branch> updateBranch(UUID branchId, Branch branch) {
        // Solo el nombre es editable: id y franquicia se conservan de lo persistido
        return getBranch(branchId)
                .map(existing -> Branch.builder()
                        .id(existing.getId())
                        .franchiseId(existing.getFranchiseId())
                        .name(branch.getName())
                        .build())
                .flatMap(branchRepositoryPort::save);
    }

    private Mono<Franchise> requireFranchise(UUID franchiseId) {
        return Mono.defer(() -> franchiseRepositoryPort.findById(franchiseId))
                .switchIfEmpty(Mono.error(() -> new FranchiseNotFoundException(franchiseId)));
    }
}
