package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.product.*;
import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.TransactionRunner;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ProductNotFoundException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.BranchTopProduct;
import com.fernandozx.franchisemanager.domain.model.Product;
import com.fernandozx.franchisemanager.domain.model.TopProductRow;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Casos de uso de productos. Reglas de negocio: un producto solo cuelga de una sucursal que existe, la
 * actualización es parcial (nombre y/o stock) y el id y la sucursal nunca cambian.
 */
@RequiredArgsConstructor
public class ProductService implements ProductUseCase {

    private final ProductRepositoryPort productRepositoryPort;
    private final BranchRepositoryPort branchRepositoryPort;
    private final FranchiseRepositoryPort franchiseRepositoryPort;
    private final TransactionRunner transactionRunner;

    /** {@inheritDoc} Genera un {@code UUID} si el id viene vacío y verifica antes la sucursal. */
    @Override
    public Mono<Product> createProduct(Product product) {
        Product toCreate = product.withId(UUID.randomUUID());
        return transactionRunner.inTransaction(() ->
                branchRepositoryPort.incrementProductCount(toCreate.branchId(), 1)
                        .switchIfEmpty(Mono.error(() -> new BranchNotFoundException(toCreate.branchId())))
                        .then(Mono.defer(() -> productRepositoryPort.create(toCreate))));
    }

    @Override
    public Mono<Void> deleteProduct(UUID id) {
        return transactionRunner.inTransaction(() ->
                        productRepositoryPort.deleteById(id)
                                .switchIfEmpty(Mono.error(() -> new ProductNotFoundException(id)))
                                .flatMap(deleted -> branchRepositoryPort.incrementProductCount(deleted.branchId(), -1)))
                .then();
    }

    @Override
    public Mono<Product> getProduct(UUID id) {
        return productRepositoryPort.findById(id)
                .switchIfEmpty(Mono.error(() -> new ProductNotFoundException(id)));
    }

    /** {@inheritDoc} Distingue una sucursal sin productos (vacío) de una inexistente (error). */
    @Override
    public Flux<Product> getProductsByBranch(UUID branchId, int page, int size) {
        // Distingue "sucursal sin productos" (vacío) de "sucursal inexistente" (404)
        return requireBranch(branchId)
                .thenMany(Flux.defer(() -> productRepositoryPort.findByBranchId(branchId, page, size)));
    }

    /** {@inheritDoc} Actualiza solo el campo {@code name} en una única operación atómica. */
    @Override
    public Mono<Product> updateName(UUID id, String name) {
        return productRepositoryPort.updateName(id, name)
                .switchIfEmpty(Mono.error(() -> new ProductNotFoundException(id)));
    }

    /** {@inheritDoc} Actualiza solo el campo {@code stock} en una única operación atómica. */
    @Override
    public Mono<Product> updateStock(UUID id, int stock) {
        return productRepositoryPort.updateStock(id, stock)
                .switchIfEmpty(Mono.error(() -> new ProductNotFoundException(id)));
    }
    @Override
    public Flux<BranchTopProduct> getTopStockProductsByFranchise(UUID franchiseId) {
        return Mono.defer(() -> franchiseRepositoryPort.findById(franchiseId))
                .switchIfEmpty(Mono.error(() -> new FranchiseNotFoundException(franchiseId)))
                .flatMapMany(franchise -> branchRepositoryPort.findByFranchiseId(franchiseId)  // ya ordenadas por nombre
                        .collectList()
                        .flatMapMany(branches -> {
                            Map<UUID, TopProductRow> topByBranch = new HashMap<>();
                            List<UUID> branchIds = branches.stream().map(Branch::id).toList();
                            return productRepositoryPort.findTopProductPerBranch(branchIds)
                                    .doOnNext(row -> topByBranch.put(row.branchId(), row))
                                    .thenMany(Flux.fromIterable(branches))
                                    .filter(branch -> topByBranch.containsKey(branch.id()))
                                    .map(branch -> {
                                        TopProductRow top = topByBranch.get(branch.id());
                                        return new BranchTopProduct(branch.id(), branch.name(),
                                                top.productId(), top.productName(), top.stock());
                                    });
                        }));
    }

    /** Devuelve la sucursal o emite {@code BranchNotFoundException}. */
    private Mono<Branch> requireBranch(UUID branchId) {
        return Mono.defer(() -> branchRepositoryPort.findById(branchId))
                .switchIfEmpty(Mono.error(() -> new BranchNotFoundException(branchId)));
    }
}
