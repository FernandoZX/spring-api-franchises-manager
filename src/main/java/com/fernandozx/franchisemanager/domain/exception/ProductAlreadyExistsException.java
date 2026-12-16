package com.fernandozx.franchisemanager.domain.exception;

/**
 * Ya existe otro producto con ese nombre en la misma sucursal (el nombre solo es único dentro de
 * su sucursal). La API la traduce a {@code 409 Conflict}.
 */
public class ProductAlreadyExistsException extends RuntimeException{
    /** @param message detalle del conflicto, normalmente con el nombre y la sucursal */
    public  ProductAlreadyExistsException(String message) {
        super(message);
    }
}
