package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Cuerpo para renombrar un producto; el stock no se toca.
 *
 * @param name nuevo nombre; obligatorio, no puede estar en blanco y es único dentro de la sucursal
 */
public record ProductNameRequest(
        @NotBlank(message = "name is required")
        String name
) {
}
