package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.product.*;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.ProductNotFoundException;
import com.fernandozx.franchisemanager.domain.model.Product;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
public class ProductService implements CreateProductUseCase, UpdateProductUseCase, GetProductUseCase, DeleteProductUseCase, ListProductUseCase {
    private final ProductRepositoryPort productRepositoryPort;

    @Override
    public Product createProduct(Product product) {
        return productRepositoryPort.save(product);
    }

    @Override
    public boolean deleteProduct(UUID id) {
        return productRepositoryPort.delete(id);
    }

    @Override
    public Product getProduct(UUID id) {
        return productRepositoryPort.findById(id).orElseThrow(()->new ProductNotFoundException("Product not found"));
    }

    @Override
    public List<Product> getProducts() {
        return productRepositoryPort.findAll();
    }

    @Override
    public Product updateProduct(UUID id, Product product) {
        return productRepositoryPort.update(id, product);
    }
}
