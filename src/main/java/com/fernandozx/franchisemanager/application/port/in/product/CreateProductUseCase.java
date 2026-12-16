package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.Product;
import reactor.core.publisher.Mono;

public interface CreateProductUseCase {
    Mono<Product> createProduct(Product product);
}
