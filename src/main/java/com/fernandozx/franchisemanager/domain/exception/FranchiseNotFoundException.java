package com.fernandozx.franchisemanager.domain.exception;

import java.util.UUID;

/** No existe la franquicia pedida. La API la traduce a {@code 404 Not Found}. */
public class FranchiseNotFoundException extends RuntimeException {
    /** @param message detalle libre del error */
    public FranchiseNotFoundException(String message) {
        super(message);
    }
    /** @param id identificador de la franquicia que no existe; se incluye en el mensaje */
    public FranchiseNotFoundException(UUID id) {
        super("Franchise: " + id + " not found");
    }
}
