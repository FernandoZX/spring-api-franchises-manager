package com.fernandozx.franchisemanager.domain.exception;

import java.util.UUID;

/**
 * No se puede borrar el recurso porque todavía tiene hijos
 * (p. ej. una franquicia con sucursales). Hay que borrar primero los hijos.
 */
public class ResourceHasDependentsException extends RuntimeException {

    /**
     * @param resource   tipo del recurso que se intentó borrar (p. ej. {@code "Branch"})
     * @param id         identificador de ese recurso
     * @param dependents nombre de los hijos que lo bloquean (p. ej. {@code "products"})
     */
    public ResourceHasDependentsException(String resource, UUID id, String dependents) {
        super(String.format("%s %s still has %s; delete them first", resource, id, dependents));
    }
}
