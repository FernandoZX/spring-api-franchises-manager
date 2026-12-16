package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import lombok.Builder;
import lombok.Data;
import lombok.ToString;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.UUID;

/**
 * Colección {@code products}. Índice único compuesto {@code {branchId, name}} (migración _0004) e índice
 * {@code {branchId, stock desc, name}} para listar por stock (migración _0005).
 */
@Data
@Document(collection = "products")
@ToString
@Builder
public class ProductDocument {

    @Id
    private UUID id;
    /** Sucursal dueña del producto (referencia al padre, no se embebe). */
    private UUID branchId;
    private String name;
    /** Unidades disponibles; el validador de la colección exige un entero mayor o igual a 0. */
    private int stock;
}
