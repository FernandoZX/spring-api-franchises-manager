package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.BranchTopProduct;
import com.fernandozx.franchisemanager.domain.model.Product;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Casos de uso de productos. Un producto siempre cuelga de una sucursal existente y su nombre y su
 * stock se cambian por separado; el id y la sucursal nunca cambian.
 */
public interface ProductUseCase {

    /**
     * Crea el producto. Genera su id y exige que {@code branchId} sea el de una sucursal existente.
     *
     * @param product producto a crear: nombre, stock y sucursal
     * @return el producto guardado. Emite {@code BranchNotFoundException} si la sucursal no existe y
     *         {@code ProductAlreadyExistsException} si ya hay otro con ese nombre en la sucursal
     */
    Mono<Product> createProduct(Product product);

    /**
     * @param id identificador del producto
     * @return el producto. Emite {@code ProductNotFoundException} si no existe
     */
    Mono<Product> getProduct(UUID id);

    /**
     * Una página de los productos de una sucursal, ordenados por nombre.
     *
     * @param branchId sucursal dueña de los productos
     * @param page     número de página, empezando en 0
     * @param size     productos por página
     * @return la página (vacía si no hay datos). Emite {@code BranchNotFoundException} si la sucursal no existe
     */
    Flux<Product> getProductsByBranch(UUID branchId, int page, int size);

    /**
     * Cambia solo el nombre; el stock, el id y la sucursal se conservan.
     *
     * @param id   producto a modificar
     * @param name nombre nuevo
     * @return el producto actualizado. Emite {@code ProductNotFoundException} si no existe y
     *         {@code ProductAlreadyExistsException} si el nombre choca con otro de la sucursal
     */
    Mono<Product> updateName(UUID id, String name);

    /**
     * Cambia solo el stock; el nombre, el id y la sucursal se conservan.
     *
     * @param id    producto a modificar
     * @param stock stock nuevo (0 o más)
     * @return el producto actualizado. Emite {@code ProductNotFoundException} si no existe
     */
    Mono<Product> updateStock(UUID id, int stock);

    /** Emite {@code ProductNotFoundException} si el producto no existe. */
    Mono<Void> deleteProduct(UUID id);

    /** El producto con más stock de cada sucursal de la franquicia (empate: por nombre). Sin productos, la sucursal no aparece. */
    Flux<BranchTopProduct> getTopStockProductsByFranchise(UUID franchiseId);


}
