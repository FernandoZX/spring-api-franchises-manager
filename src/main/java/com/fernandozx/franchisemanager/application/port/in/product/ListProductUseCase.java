package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.Product;
import reactor.core.publisher.Flux;

import java.util.UUID;

public interface ListProductUseCase {
    Flux<Product> getProducts();

    /** Productos de una sucursal; emite {@code BranchNotFoundException} si la sucursal no existe. */
    Flux<Product> getProductsByBranch(UUID branchId);
    Flux<Product> getProductsByBranch(UUID branchId, int page, int size);
}
