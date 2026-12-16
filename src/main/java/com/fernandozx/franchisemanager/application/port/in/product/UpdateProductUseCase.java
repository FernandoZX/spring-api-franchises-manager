package com.fernandozx.franchisemanager.application.port.in.product;

import com.fernandozx.franchisemanager.domain.model.Product;
import reactor.core.publisher.Mono;

import java.util.UUID;

public interface UpdateProductUseCase {
    Mono<Product> updateProduct(UUID id, Product product);
}
