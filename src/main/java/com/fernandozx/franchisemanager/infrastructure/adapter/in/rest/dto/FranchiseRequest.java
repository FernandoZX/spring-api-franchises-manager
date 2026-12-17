package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo para crear o renombrar una franquicia.
 *
 * @param name nombre de la franquicia; obligatorio, no puede estar en blanco y es único
 */
public record FranchiseRequest(
        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name cannot exceed 100 characters")
        String name
) {
}
