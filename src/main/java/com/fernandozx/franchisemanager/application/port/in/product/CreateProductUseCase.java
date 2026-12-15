package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.Product;

public interface CreateProductUseCase {
    Product createProduct(Product product);
}
