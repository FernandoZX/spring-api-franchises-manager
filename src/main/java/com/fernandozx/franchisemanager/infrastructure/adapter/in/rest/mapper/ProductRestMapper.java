package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper;

import com.fernandozx.franchisemanager.domain.model.Product;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.*;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Convierte entre los DTO REST de productos (y del listado por stock) y el modelo de dominio. */
@Component
public class ProductRestMapper {

    /** Para crear: la sucursal sale de la ruta, nunca del cuerpo. */
    public Product toDomain(UUID branchId, ProductRequest request) {
        return Product.builder()
                .branchId(branchId)
                .name(request.name().strip())
                .stock(request.stock())
                .build();
    }

    /** Producto de dominio a DTO de respuesta. */
    public ProductResponse toResponse(Product product) {
        return new ProductResponse(product.id(), product.branchId(), product.name(), product.stock());
    }

}
