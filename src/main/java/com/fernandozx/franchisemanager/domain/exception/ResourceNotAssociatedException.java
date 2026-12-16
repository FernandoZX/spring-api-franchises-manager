package com.fernandozx.franchisemanager.domain.exception;

import java.util.UUID;

/**
 * El recurso hijo existe, pero no pertenece al padre indicado
 * (p. ej. el producto no es de esa sucursal). Para el cliente equivale a "no encontrado".
 */
public class ResourceNotAssociatedException extends RuntimeException {

    public ResourceNotAssociatedException(String child, UUID childId, String parent, UUID parentId) {
        super(String.format("%s %s does not belong to %s %s", child, childId, parent, parentId));
    }
}
