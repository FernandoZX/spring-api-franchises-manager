package com.fernandozx.franchisemanager.application.port.out;

import com.fernandozx.franchisemanager.domain.model.Product;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductRepositoryPort {
    Product save(Product franchise);
    Product update(UUID id, Product franchise);
    List<Product> findAll();
    Optional<Product> findById(UUID id);
    boolean delete(UUID id);
}
