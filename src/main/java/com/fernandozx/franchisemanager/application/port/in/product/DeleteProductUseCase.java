package com.fernandozx.franchisemanager.application.port.in.product;

import reactor.core.publisher.Mono;

import java.util.UUID;

/** Caso de uso: eliminar un producto. */
public interface DeleteProductUseCase {

    /** Emite {@code ProductNotFoundException} si el producto no existe. */
    Mono<Void> deleteProduct(UUID id);

    /** Como {@link #deleteProduct}, pero exige que el producto pertenezca a la sucursal. */
    Mono<Void> deleteProductFromBranch(UUID branchId, UUID productId);
}
