package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import java.util.UUID;

/**
 * Un elemento de la respuesta de {@code GET /franchises/{franchiseId}/products/top-stock}: el producto con
 * más stock de una sucursal de la franquicia.
 */
public record TopStockProductResponse(UUID branchId, String branchName,
                                      UUID productId, String productName, int stock) {
}
