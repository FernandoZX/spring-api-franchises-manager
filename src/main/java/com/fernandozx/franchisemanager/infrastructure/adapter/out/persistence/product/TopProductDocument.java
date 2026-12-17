package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import org.springframework.data.annotation.Id;

import java.util.UUID;

/**
 * Fila que devuelve la agregación de {@code findTopProductPerBranch}. Es solo el tipo de salida del
 * {@code $group}, no una colección: el {@code _id} del grupo es la sucursal.
 */
public record TopProductDocument(@Id UUID branchId, UUID productId, String productName, int stock) {
}
