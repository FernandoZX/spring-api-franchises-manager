package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import java.util.UUID;

/**
 * Producto tal como se devuelve por la API.
 *
 * @param id       identificador del producto
 * @param branchId sucursal a la que pertenece
 * @param name     nombre del producto
 * @param stock    unidades disponibles
 */
public record ProductResponse(
        UUID id,
        UUID branchId,
        String name,
        int stock
) {
}
