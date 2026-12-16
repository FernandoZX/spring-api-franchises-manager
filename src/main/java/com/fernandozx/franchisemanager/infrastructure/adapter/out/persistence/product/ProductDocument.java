package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import lombok.Builder;
import lombok.Data;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.UUID;

/** Colección {@code products}. Índice único compuesto {@code {branchId, name}} (migración _0004). */
@Data
@Document(collection = "products")
@ToString
@Builder
public class ProductDocument {

    @Id
    private UUID id;
    private UUID branchId;
    private String name;
    private int stock;
}
