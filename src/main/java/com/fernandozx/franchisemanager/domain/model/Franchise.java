package com.fernandozx.franchisemanager.domain.model;

import lombok.*;

import java.util.List;
import java.util.UUID;

/** Raíz de su propio agregado. Sus sucursales viven aparte y la referencian por {@code franchiseId}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Franchise {
    @EqualsAndHashCode.Include
    private UUID id;

    private String name;

    private List<Branch> branches;
}
