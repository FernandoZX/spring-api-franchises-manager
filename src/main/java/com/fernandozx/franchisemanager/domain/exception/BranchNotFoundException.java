package com.fernandozx.franchisemanager.domain.exception;

import java.util.UUID;

/** No existe la sucursal pedida. La API la traduce a {@code 404 Not Found}. */
public class BranchNotFoundException extends RuntimeException {
    /** @param id identificador de la sucursal que no existe; se incluye en el mensaje como "Branch <id> not found" */
    public BranchNotFoundException(UUID id) {
        super("Branch " + id + " not found");
    }
}
