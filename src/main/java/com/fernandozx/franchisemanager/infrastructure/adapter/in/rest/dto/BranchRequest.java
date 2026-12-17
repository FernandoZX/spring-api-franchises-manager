package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo para crear o renombrar una sucursal. La franquicia nunca viaja aquí: sale de la ruta.
 *
 * @param name nombre de la sucursal; obligatorio y no puede estar en blanco
 */
public record BranchRequest(
        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name cannot exceed 100 characters")
        String name
) {
}
