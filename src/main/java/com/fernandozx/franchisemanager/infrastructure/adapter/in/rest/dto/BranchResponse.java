package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import java.util.UUID;

/**
 * Sucursal tal como se devuelve por la API.
 *
 * @param id          identificador de la sucursal
 * @param franchiseId franquicia a la que pertenece
 * @param name        nombre de la sucursal
 */
public record BranchResponse(
        UUID id,
        UUID franchiseId,
        String name
) {
}
