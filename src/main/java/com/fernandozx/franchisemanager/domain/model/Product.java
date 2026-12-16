package com.fernandozx.franchisemanager.domain.model;

import lombok.*;

import java.util.UUID;

/** Producto de una sucursal. Su nombre es único dentro de la sucursal ({@code branchId}). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Product {
    @EqualsAndHashCode.Include
    private UUID id;

    /** Sucursal a la que pertenece el producto. */
    private UUID branchId;

    private String name;
    /**
     * Unidades disponibles (nunca negativo). Es {@code Integer} y no {@code int} para distinguir
     * "no informado" ({@code null}) de {@code 0} en las actualizaciones parciales.
     */
    private Integer stock;
}
