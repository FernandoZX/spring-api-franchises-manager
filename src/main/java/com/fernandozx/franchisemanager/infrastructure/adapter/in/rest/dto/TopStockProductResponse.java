package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import java.util.List;
import java.util.UUID;

/**
 * Respuesta de D6: {@code franchises} con sus sucursales, y en cada sucursal su producto de más stock.
 * El endpoint es por franquicia puntual, así que {@code franchises} trae un único elemento.
 */
public record TopStockProductResponse(List<FranchiseTopStock> franchises) {

    public record FranchiseTopStock(UUID id, String name, List<BranchTopStock> branches) {
    }

    public record BranchTopStock(UUID id, String name, List<ProductTopStock> products) {
    }

    public record ProductTopStock(UUID id, String name, Integer stock) {
    }
}
