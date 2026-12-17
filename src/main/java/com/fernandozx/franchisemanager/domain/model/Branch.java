package com.fernandozx.franchisemanager.domain.model;

import lombok.Builder;

import java.util.Objects;
import java.util.UUID;

/**
 * Sucursal de una franquicia. Sus productos viven aparte y la referencian por {@code branchId}.
 * Es inmutable: para cambiar algo se crea un objeto nuevo.
 *
 * @param id          {@code null} mientras no se ha persistido; el caso de uso de creación asigna uno nuevo
 * @param franchiseId franquicia a la que pertenece; obligatoria
 * @param name        nombre de la sucursal; obligatorio y no puede estar en blanco
 */
@Builder
public record Branch(UUID id, UUID franchiseId, String name) {

    public Branch {
        Objects.requireNonNull(franchiseId, "Branch franchiseId is required");
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Branch name must not be blank");
        }
    }

    /** Copia de la sucursal con otro id. */
    public Branch withId(UUID id) {
        return new Branch(id, franchiseId, name);
    }
}
