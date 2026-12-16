package com.fernandozx.franchisemanager.application.port.out;

import com.fernandozx.franchisemanager.domain.model.Product;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface ProductRepositoryPort {
    /** Inserta sin reemplazar; emite {@code ProductAlreadyExistsException} si el nombre ya existe en la sucursal. */
    Mono<Product> create(Product product);
    /** Guarda el producto; emite {@code ProductAlreadyExistsException} si el nombre choca con otro de la sucursal. */
    Mono<Product> save(Product product);
    Flux<Product> findAll();
    Flux<Product> findByBranchId(UUID branchId);
    Flux<Product> findByBranchId(UUID branchId, int page, int size);
    Mono<Boolean> existsByBranchId(UUID branchId);
    /** Todos los productos de la sucursal, del que tiene más stock al que tiene menos (empate: por nombre). */
    Flux<Product> findByBranchIdOrderByStockDesc(UUID branchId);
    Mono<Product> findById(UUID id);
    Mono<Boolean> delete(UUID id);
}
