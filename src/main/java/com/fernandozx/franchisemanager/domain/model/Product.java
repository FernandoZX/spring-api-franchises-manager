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

    private UUID branchId;

    private String name;
    private Integer stock;
}
