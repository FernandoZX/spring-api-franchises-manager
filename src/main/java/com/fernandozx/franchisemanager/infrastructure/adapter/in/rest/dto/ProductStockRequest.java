package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * Cuerpo para cambiar el stock de un producto; el nombre no se toca.
 *
 * @param stock nuevas unidades disponibles; obligatorio y no puede ser negativo
 */
public record ProductStockRequest(

        @NotNull(message = "stock is required")
        @Min(value = 0, message = "stock cannot be negative")
        Integer stock
) {
}
