package com.fernandozx.franchisemanager.domain.model;

import lombok.*;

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

    private UUID franchiseId;

    private String name;
}
