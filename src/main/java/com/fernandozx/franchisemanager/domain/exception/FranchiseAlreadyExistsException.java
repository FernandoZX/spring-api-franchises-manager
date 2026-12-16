package com.fernandozx.franchisemanager.domain.exception;

/** Ya existe otra franquicia con ese nombre (el nombre es único). La API la traduce a {@code 409 Conflict}. */
public class FranchiseAlreadyExistsException extends RuntimeException {
    /** @param message detalle del conflicto, normalmente con el nombre repetido */
    public FranchiseAlreadyExistsException(String message) {
        super(message);
    }
}
