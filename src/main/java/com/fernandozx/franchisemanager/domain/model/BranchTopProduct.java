package com.fernandozx.franchisemanager.domain.model;

/** Modelo de lectura: el producto con más stock de una sucursal. */
public record BranchTopProduct(Branch branch, Product product) {
}
