package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.franchise;

import lombok.Builder;
import lombok.Data;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.UUID;

/** Colección {@code franchises}. Índice único sobre {@code name} (migración _0001). */
@Data
@Document(collection = "franchises")
@ToString
@Builder
public class FranchiseDocument {

    @Id
    private UUID id;
    private String name;
    private long branchCount;
}
