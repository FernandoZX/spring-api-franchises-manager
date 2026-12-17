package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Cuerpo para crear un producto. La sucursal nunca viaja aquí: sale de la ruta.
 *
 * @param name  nombre del producto; obligatorio, no puede estar en blanco y es único dentro de la sucursal
 * @param stock unidades disponibles; obligatorio y no puede ser negativo
 */
public record ProductRequest(
        @NotBlank(message = "name is required")
        @Size(max = 100, message = "name cannot exceed 100 characters")
        String name,

        @NotNull(message = "stock is required")
        @Min(value = 0, message = "stock cannot be negative")
        Integer stock
) {
}
