package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Cuerpo para crear o renombrar una sucursal. La franquicia nunca viaja aquí: sale de la ruta.
 *
 * @param name nombre de la sucursal; obligatorio y no puede estar en blanco
 */
public record BranchRequest(
        @NotBlank(message = "name is required")
        String name
) {
}
