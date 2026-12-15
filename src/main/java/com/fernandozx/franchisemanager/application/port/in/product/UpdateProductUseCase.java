package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.Product;

import java.util.UUID;

public interface UpdateProductUseCase {
    Product updateProduct(UUID id, Product product);
}
