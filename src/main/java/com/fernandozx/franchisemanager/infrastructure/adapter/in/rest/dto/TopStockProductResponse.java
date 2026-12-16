package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto;

import java.util.List;
import java.util.UUID;

/**
 * Respuesta del listado de productos por sucursal de mayor a menor stock: {@code franchises} con sus
 * sucursales y, en cada sucursal, todos sus productos. Con el endpoint por franquicia puntual
 * {@code franchises} trae un único elemento; con {@code max-stock}, una página de franquicias.
 */
public record TopStockProductResponse(List<FranchiseTopStock> franchises) {

    /**
     * @param id       identificador de la franquicia
     * @param name     nombre de la franquicia
     * @param branches sus sucursales, por nombre
     */
    public record FranchiseTopStock(UUID id, String name, List<BranchTopStock> branches) {
    }

    /**
     * @param id       identificador de la sucursal
     * @param name     nombre de la sucursal
     * @param products todos sus productos, de mayor a menor stock; vacío si no tiene
     */
    public record BranchTopStock(UUID id, String name, List<ProductTopStock> products) {
    }

    /**
     * @param id    identificador del producto
     * @param name  nombre del producto
     * @param stock unidades disponibles
     */
    public record ProductTopStock(UUID id, String name, Integer stock) {
    }
}
