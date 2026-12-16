package com.fernandozx.franchisemanager.application.port.out;

import com.fernandozx.franchisemanager.domain.model.Product;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Puerto de salida de persistencia de productos. Solo operaciones de almacenamiento: las reglas de
 * negocio (que exista la sucursal, qué campos cambian) viven en los casos de uso.
 */
public interface ProductRepositoryPort {
    /** Inserta sin reemplazar; emite {@code ProductAlreadyExistsException} si el nombre ya existe en la sucursal. */
    Mono<Product> create(Product product);
    /** Guarda el producto; emite {@code ProductAlreadyExistsException} si el nombre choca con otro de la sucursal. */
    Mono<Product> save(Product product);
    /** Todos los productos, sin paginar. */
    Flux<Product> findAll();
    /** Todos los productos de la sucursal, ordenados por nombre. */
    Flux<Product> findByBranchId(UUID branchId);
    /** Una página de los productos de la sucursal ordenados por nombre. {@code page} empieza en 0. */
    Flux<Product> findByBranchId(UUID branchId, int page, int size);
    /** {@code true} si la sucursal tiene al menos un producto. */
    Mono<Boolean> existsByBranchId(UUID branchId);
    /** Todos los productos de la sucursal, del que tiene más stock al que tiene menos (empate: por nombre). */
    Flux<Product> findByBranchIdOrderByStockDesc(UUID branchId);
    /** Emite vacío si no existe. */
    Mono<Product> findById(UUID id);
    /** Emite {@code true} si borró el producto, {@code false} si no existía. */
    Mono<Boolean> delete(UUID id);
}
