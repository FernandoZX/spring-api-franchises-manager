package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.branch;

import lombok.Builder;
import lombok.Data;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.UUID;

/** Colección {@code branches}. Índice sobre {@code franchiseId} (migración _0004). */
@Data
@Document(collection = "branches")
@ToString
@Builder
public class BranchDocument {

    @Id
    private UUID id;
    /** Franquicia dueña de la sucursal (referencia al padre, no se embebe). */
    private UUID franchiseId;
    private String name;
    private long productCount;
}
