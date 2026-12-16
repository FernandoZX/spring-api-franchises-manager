package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.Product;
import reactor.core.publisher.Flux;

import java.util.UUID;

/** Caso de uso: listar productos. */
public interface ListProductUseCase {
    /** Todos los productos de todas las sucursales, sin paginar. La API no lo expone. */
    Flux<Product> getProducts();

    /** Productos de una sucursal; emite {@code BranchNotFoundException} si la sucursal no existe. */
    Flux<Product> getProductsByBranch(UUID branchId);

    /**
     * Una página de los productos de una sucursal, ordenados por nombre.
     *
     * @param branchId sucursal dueña de los productos
     * @param page     número de página, empezando en 0
     * @param size     productos por página
     * @return la página (vacía si no hay datos). Emite {@code BranchNotFoundException} si la sucursal no existe
     */
    Flux<Product> getProductsByBranch(UUID branchId, int page, int size);
}
