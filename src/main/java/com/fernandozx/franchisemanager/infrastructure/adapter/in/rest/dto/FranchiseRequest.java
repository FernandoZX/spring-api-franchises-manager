package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Cuerpo para crear o renombrar una franquicia.
 *
 * @param name nombre de la franquicia; obligatorio, no puede estar en blanco y es único
 */
public record FranchiseRequest(
        @NotBlank(message = "name is required")
        String name
) {
}
