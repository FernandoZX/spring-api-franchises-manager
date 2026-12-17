package com.fernandozx.franchisemanager.domain.exception;

/**
 * Ya existe otra sucursal con ese nombre en la misma franquicia (el nombre solo es único dentro de
 * su franquicia). La API la traduce a {@code 409 Conflict}.
 */
public class BranchAlreadyExistsException extends RuntimeException {
    /** @param message detalle del conflicto, normalmente con el nombre y la franquicia */
    public BranchAlreadyExistsException(String message) {
        super(message);
    }
}
