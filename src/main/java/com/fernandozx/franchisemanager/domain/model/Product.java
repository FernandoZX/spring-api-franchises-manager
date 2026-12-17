package com.fernandozx.franchisemanager.domain.model;

import lombok.Builder;

import java.util.Objects;
import java.util.UUID;

/**
 * Producto de una sucursal. Su nombre es único dentro de la sucursal ({@code branchId}).
 * Es inmutable: para cambiar algo se crea un objeto nuevo.
 *
 * @param id       {@code null} mientras no se ha persistido; el caso de uso de creación asigna uno nuevo
 * @param branchId sucursal a la que pertenece; obligatoria
 * @param name     nombre del producto; obligatorio y no puede estar en blanco
 * @param stock    unidades disponibles; nunca negativo
 */
@Builder
public record Product(UUID id, UUID branchId, String name, int stock) {

    public Product {
        Objects.requireNonNull(branchId, "Product branchId is required");
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name must not be blank");
        }
        if (stock < 0) {
            throw new IllegalArgumentException("Product stock must not be negative");
        }
    }

    /** Copia del producto con otro id. */
    public Product withId(UUID id) {
        return new Product(id, branchId, name, stock);
    }
}
