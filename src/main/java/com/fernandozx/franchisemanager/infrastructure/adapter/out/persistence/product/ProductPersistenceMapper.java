package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import com.fernandozx.franchisemanager.domain.model.Product;
import com.fernandozx.franchisemanager.infrastructure.adapter.out.mapper.PersistenceMapper;
import org.springframework.stereotype.Component;

/** Convierte entre {@code Product} y {@code ProductDocument}. */
@Component
public class ProductPersistenceMapper implements PersistenceMapper<Product, ProductDocument> {

    @Override
    public ProductDocument toDocument(Product product) {
        return ProductDocument.builder()
                .id(product.getId())
                .branchId(product.getBranchId())
                .name(product.getName())
                .stock(product.getStock())
                .build();
    }

    @Override
    public Product toDomain(ProductDocument document) {
        return new Product(
                document.getId(),
                document.getBranchId(),
                document.getName(),
                document.getStock()
        );
    }
}
