package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import java.util.UUID;

/**
 * Franquicia tal como se devuelve por la API.
 *
 * @param id   identificador de la franquicia
 * @param name nombre de la franquicia
 */
public record FranchiseResponse(
        UUID id,
        String name
) {
}
