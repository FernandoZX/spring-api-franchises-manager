package com.fernandozx.franchisemanager.domain.exception;

import java.util.UUID;

/** No existe la franquicia pedida. La API la traduce a {@code 404 Not Found}. */
public class FranchiseNotFoundException extends RuntimeException {
    /** @param id identificador de la franquicia que no existe; se incluye en el mensaje como "Franchise <id> not found" */
    public FranchiseNotFoundException(UUID id) {
        super("Franchise " + id + " not found");
    }
}
