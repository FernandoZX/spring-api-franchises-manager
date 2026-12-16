package com.fernandozx.franchisemanager.domain.model;

import lombok.*;

/**
 * Modelo de lectura del listado de productos por sucursal: una franquicia con todas sus sucursales
 * (por nombre) y, en {@code products} de cada sucursal, todos sus productos de mayor a menor stock.
 * La franquicia viaja dentro de este envoltorio y no como un {@link Franchise} suelto para dejar
 * claro que sus sucursales están pobladas con productos.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class FranchiseBranchTopProduct {
    /** La franquicia con sus sucursales y los productos de cada una ya cargados. */
    private Franchise franchise;
}
