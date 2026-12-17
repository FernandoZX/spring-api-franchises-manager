package com.fernandozx.franchisemanager.domain.model;

import lombok.Builder;

import java.util.UUID;

/**
 * Raíz de su propio agregado. Sus sucursales viven aparte y la referencian por {@code franchiseId}.
 * Es inmutable: para cambiar algo se crea un objeto nuevo.
 *
 * @param id   {@code null} mientras no se ha persistido; el caso de uso de creación asigna uno nuevo
 * @param name nombre de la franquicia; obligatorio y no puede estar en blanco
 */
@Builder
public record Franchise(UUID id, String name) {

    public Franchise {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Franchise name must not be blank");
        }
    }

    /** Copia de la franquicia con otro id. */
    public Franchise withId(UUID id) {
        return new Franchise(id, name);
    }
}
