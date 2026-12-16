package com.fernandozx.franchisemanager.application.port.in.product;

import reactor.core.publisher.Mono;

import java.util.UUID;

public interface DeleteProductUseCase {

    Mono<Void> deleteProduct(UUID id);

    /** Como {@link #deleteProduct}, pero exige que el producto pertenezca a la sucursal. */
    Mono<Void> deleteProductFromBranch(UUID branchId, UUID productId);
}
