package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper;

import com.fernandozx.franchisemanager.domain.model.BranchTopProduct;
import com.fernandozx.franchisemanager.domain.model.Product;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.*;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class ProductRestMapper {

    /** Para crear: la sucursal sale de la ruta, nunca del cuerpo. */
    public Product toDomain(UUID branchId, ProductRequest request) {
        return Product.builder()
                .branchId(branchId)
                .name(request.name())
                .stock(request.stock())
                .build();
    }

    /** Para actualizar: nombre y stock son editables; el servicio conserva id y sucursal. */
    public Product toDomain(ProductNameRequest request) {
        return Product.builder()
                .name(request.name())
                .build();
    }

    public Product toDomain(ProductStockRequest request){
        return Product.builder().stock(request.stock()).build();
    }

    public ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getBranchId(), product.getName(), product.getStock());
    }

    public TopStockProductResponse toResponse(BranchTopProduct top) {
        return new TopStockProductResponse(
                top.branch().getId(),
                top.branch().getName(),
                top.product().getId(),
                top.product().getName(),
                top.product().getStock());
    }
}
