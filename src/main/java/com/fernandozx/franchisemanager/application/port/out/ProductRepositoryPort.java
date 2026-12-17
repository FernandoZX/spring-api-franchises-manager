package com.fernandozx.franchisemanager.application.port.out;

import com.fernandozx.franchisemanager.domain.model.Product;
import com.fernandozx.franchisemanager.domain.model.TopProductRow;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Collection;
import java.util.UUID;

/**
 * Puerto de salida de persistencia de productos. Solo operaciones de almacenamiento: las reglas de
 * negocio (que exista la sucursal, qué campos cambian) viven en los casos de uso.
 */
public interface ProductRepositoryPort {
    /** Inserta sin reemplazar; emite {@code ProductAlreadyExistsException} si el nombre ya existe en la sucursal. */
    Mono<Product> create(Product product);
    /** Una página de los productos de la sucursal ordenados por nombre. {@code page} empieza en 0. */
    Flux<Product> findByBranchId(UUID branchId, int page, int size);

    /**
     * El producto con más stock de cada sucursal de {@code branchIds} (empate: el primero por nombre). Una
     * sucursal sin productos no emite fila, y las filas salen sin un orden garantizado.
     */
    Flux<TopProductRow> findTopProductPerBranch(Collection<UUID> branchIds);
    /** Emite vacío si no existe. */
    Mono<Product> findById(UUID id);
    /**
     * Cambia solo {@code name} y devuelve el producto ya actualizado; vacío si no existe. Emite
     * {@code ProductAlreadyExistsException} si otro producto de la misma sucursal ya tiene ese nombre.
     */
    Mono<Product> updateName(UUID id, String name);

    /** Cambia solo {@code stock} y devuelve el producto ya actualizado; vacío si no existe. */
    Mono<Product> updateStock(UUID id, int stock);

    /** Borra el producto y lo devuelve; vacío si no existe. */
    Mono<Product> deleteById(UUID id);
}
