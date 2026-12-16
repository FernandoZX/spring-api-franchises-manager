package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.Product;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Caso de uso: consultar un producto por su id. */
public interface GetProductUseCase {
    /**
     * @param id identificador del producto
     * @return el producto. Emite {@code ProductNotFoundException} si no existe
     */
    Mono<Product> getProduct(UUID id);
}
