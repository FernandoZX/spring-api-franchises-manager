package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.product.*;
import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ProductNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceNotAssociatedException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Product;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

@RequiredArgsConstructor
public class ProductService implements CreateProductUseCase, UpdateProductUseCase, GetProductUseCase, DeleteProductUseCase, ListProductUseCase {

    private final ProductRepositoryPort productRepositoryPort;
    private final BranchRepositoryPort branchRepositoryPort;

    @Override
    public Mono<Product> createProduct(Product product) {
        if (product.getId() == null) {
            product.setId(UUID.randomUUID());
        }
        // El producto solo puede colgar de una sucursal existente
        return requireBranch(product.getBranchId())
                .then(Mono.defer(() -> productRepositoryPort.create(product)));
    }

    @Override
    public Mono<Void> deleteProduct(UUID id) {
        return productRepositoryPort.delete(id)
                .filter(Boolean::booleanValue)
                .switchIfEmpty(Mono.error(() -> new ProductNotFoundException(id)))
                .then();
    }

    @Override
    public Mono<Void> deleteProductFromBranch(UUID branchId, UUID productId) {
        return getProduct(productId)
                .flatMap(product -> branchId.equals(product.getBranchId())
                        ? deleteProduct(productId)
                        : Mono.error(new ResourceNotAssociatedException("Product", productId, "branch", branchId)));
    }

    @Override
    public Mono<Product> getProduct(UUID id) {
        return productRepositoryPort.findById(id)
                .switchIfEmpty(Mono.error(() -> new ProductNotFoundException(id)));
    }

    @Override
    public Flux<Product> getProducts() {
        return productRepositoryPort.findAll();
    }

    @Override
    public Flux<Product> getProductsByBranch(UUID branchId) {
        // Distingue "sucursal sin productos" (vacío) de "sucursal inexistente" (404)
        return requireBranch(branchId)
                .thenMany(Flux.defer(() -> productRepositoryPort.findByBranchId(branchId)));
    }

    @Override
    public Flux<Product> getProductsByBranch(UUID branchId, int page, int size) {
        // Distingue "sucursal sin productos" (vacío) de "sucursal inexistente" (404)
        return requireBranch(branchId)
                .thenMany(Flux.defer(() -> productRepositoryPort.findByBranchId(branchId, page, size)));
    }

    @Override
    public Mono<Product> updateProduct(UUID id, Product product) {
        // Actualización parcial: solo cambian los campos informados (no nulos).
        // Id y sucursal siempre se conservan de lo persistido.
        return getProduct(id)
                .map(existing -> new Product(
                        existing.getId(),
                        existing.getBranchId(),
                        product.getName() != null ? product.getName() : existing.getName(),
                        product.getStock() != null ? product.getStock() : existing.getStock()))
                .flatMap(productRepositoryPort::save);
    }

    private Mono<Branch> requireBranch(UUID branchId) {
        return Mono.defer(() -> branchRepositoryPort.findById(branchId))
                .switchIfEmpty(Mono.error(() -> new BranchNotFoundException(branchId)));
    }
}
