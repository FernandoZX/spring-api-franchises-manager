package com.fernandozx.franchisemanager.domain.model;

import lombok.*;

import java.util.List;
import java.util.UUID;

/** Sucursal de una franquicia. Sus productos viven aparte y la referencian por {@code branchId}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Branch {
    @EqualsAndHashCode.Include
    private UUID id;

    /** Franquicia a la que pertenece la sucursal. */
    private UUID franchiseId;

    private String name;

    /**
     * Productos de la sucursal. Solo viene rellena en las lecturas que los incluyen (p. ej. el listado
     * de productos por sucursal); en el resto es {@code null}.
     */
    private List<Product> products;
}
