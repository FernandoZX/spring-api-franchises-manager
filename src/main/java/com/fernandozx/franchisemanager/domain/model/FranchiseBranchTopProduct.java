package com.fernandozx.franchisemanager.domain.model;

import lombok.*;

/**
 * Modelo de lectura de D6: la franquicia con sus sucursales, cada una con un único producto
 * en {@code products}: el de más stock (empate: el primero por nombre).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class FranchiseBranchTopProduct {
    private Franchise franchise;
}
