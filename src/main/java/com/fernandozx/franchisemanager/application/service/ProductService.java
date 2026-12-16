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

/**
 * Casos de uso de productos. Reglas de negocio: un producto solo cuelga de una sucursal que existe, la
 * actualización es parcial (nombre y/o stock) y el id y la sucursal nunca cambian.
 */
@RequiredArgsConstructor
public class ProductService implements CreateProductUseCase, UpdateProductUseCase, GetProductUseCase, DeleteProductUseCase, ListProductUseCase {

    private final ProductRepositoryPort productRepositoryPort;
    private final BranchRepositoryPort branchRepositoryPort;

    /** {@inheritDoc} Genera un {@code UUID} si el id viene vacío y verifica antes la sucursal. */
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

    /** {@inheritDoc} Si el producto es de otra sucursal emite {@code ResourceNotAssociatedException}. */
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

    /** {@inheritDoc} Distingue una sucursal sin productos (vacío) de una inexistente (error). */
    @Override
    public Flux<Product> getProductsByBranch(UUID branchId) {
        // Distingue "sucursal sin productos" (vacío) de "sucursal inexistente" (404)
        return requireBranch(branchId)
                .thenMany(Flux.defer(() -> productRepositoryPort.findByBranchId(branchId)));
    }

    /** {@inheritDoc} Distingue una sucursal sin productos (vacío) de una inexistente (error). */
    @Override
    public Flux<Product> getProductsByBranch(UUID branchId, int page, int size) {
        // Distingue "sucursal sin productos" (vacío) de "sucursal inexistente" (404)
        return requireBranch(branchId)
                .thenMany(Flux.defer(() -> productRepositoryPort.findByBranchId(branchId, page, size)));
    }

    /** {@inheritDoc} Un campo nulo en {@code product} conserva el valor persistido. */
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

    /** Devuelve la sucursal o emite {@code BranchNotFoundException}. */
    private Mono<Branch> requireBranch(UUID branchId) {
        return Mono.defer(() -> branchRepositoryPort.findById(branchId))
                .switchIfEmpty(Mono.error(() -> new BranchNotFoundException(branchId)));
    }
}
