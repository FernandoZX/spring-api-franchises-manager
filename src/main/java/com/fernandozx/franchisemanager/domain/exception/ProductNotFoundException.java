package com.fernandozx.franchisemanager.domain.exception;

import java.util.UUID;

/** No existe el producto pedido. La API la traduce a {@code 404 Not Found}. */
public class ProductNotFoundException extends RuntimeException {
    /** @param id identificador del producto que no existe; se incluye en el mensaje */
    public ProductNotFoundException(UUID id) {
        super("Product " + id + " not found");
    }
    /** @param message detalle libre del error */
    public ProductNotFoundException(String message) { super(message); }
}
