package com.fernandozx.franchisemanager.domain.exception;

import java.util.UUID;

/** No existe la sucursal pedida. La API la traduce a {@code 404 Not Found}. */
public class BranchNotFoundException extends RuntimeException {
    /** @param message detalle libre del error */
    public BranchNotFoundException(String message) {
        super(message);
    }
    /** @param id identificador de la sucursal que no existe; se incluye en el mensaje */
    public BranchNotFoundException(UUID id) {
        super(String.format("Branch with id %s not found", id));
    }
}
