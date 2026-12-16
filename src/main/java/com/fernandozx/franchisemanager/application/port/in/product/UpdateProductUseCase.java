package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.Product;
import reactor.core.publisher.Mono;

import java.util.UUID;

/** Caso de uso: modificar el nombre y/o el stock de un producto. */
public interface UpdateProductUseCase {
    /**
     * Actualización parcial: cambian solo los campos no nulos de {@code product} ({@code name} y/o
     * {@code stock}); el id y la sucursal se conservan.
     *
     * @param id      producto a modificar
     * @param product cambios a aplicar
     * @return el producto actualizado. Emite {@code ProductNotFoundException} si no existe y
     *         {@code ProductAlreadyExistsException} si el nuevo nombre choca con otro de la sucursal
     */
    Mono<Product> updateProduct(UUID id, Product product);
}
