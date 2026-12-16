package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.Product;
import reactor.core.publisher.Mono;

/** Caso de uso: crear un producto dentro de una sucursal. */
public interface CreateProductUseCase {
    /**
     * Crea el producto. Genera su id y exige que {@code branchId} sea el de una sucursal existente.
     *
     * @param product producto a crear: nombre, stock y sucursal
     * @return el producto guardado. Emite {@code BranchNotFoundException} si la sucursal no existe y
     *         {@code ProductAlreadyExistsException} si ya hay otro con ese nombre en la sucursal
     */
    Mono<Product> createProduct(Product product);
}
