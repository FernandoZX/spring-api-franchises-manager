package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper;

import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.domain.model.FranchiseBranchTopProduct;
import com.fernandozx.franchisemanager.domain.model.Product;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.*;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

/** Convierte entre los DTO REST de productos (y del listado por stock) y el modelo de dominio. */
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

    /** Para renombrar: solo trae el nombre; el stock queda nulo y el servicio lo conserva. */
    public Product toDomain(ProductNameRequest request) {
        return Product.builder()
                .name(request.name())
                .build();
    }

    /** Para cambiar el stock: solo trae el stock; el nombre queda nulo y el servicio lo conserva. */
    public Product toDomain(ProductStockRequest request){
        return Product.builder().stock(request.stock()).build();
    }

    /** Producto de dominio a DTO de respuesta. */
    public ProductResponse toResponse(Product product) {
        return new ProductResponse(product.getId(), product.getBranchId(), product.getName(), product.getStock());
    }

    /** Una franquicia: {@code franchises} trae un único elemento. */
    public TopStockProductResponse toResponse(FranchiseBranchTopProduct top) {
        return toResponse(List.of(top));
    }

    /** Varias franquicias, en el mismo orden de la lista. */
    public TopStockProductResponse toResponse(List<FranchiseBranchTopProduct> tops) {
        return new TopStockProductResponse(tops.stream()
                .map(top -> toFranchiseTopStock(top.getFranchise()))
                .toList());
    }

    private TopStockProductResponse.FranchiseTopStock toFranchiseTopStock(Franchise franchise) {
        List<Branch> branches = franchise.getBranches() == null ? List.of() : franchise.getBranches();
        return new TopStockProductResponse.FranchiseTopStock(
                franchise.getId(),
                franchise.getName(),
                branches.stream().map(this::toBranchTopStock).toList());
    }

    private TopStockProductResponse.BranchTopStock toBranchTopStock(Branch branch) {
        List<Product> products = branch.getProducts() == null ? List.of() : branch.getProducts();
        return new TopStockProductResponse.BranchTopStock(
                branch.getId(),
                branch.getName(),
                products.stream()
                        .map(product -> new TopStockProductResponse.ProductTopStock(
                                product.getId(), product.getName(), product.getStock()))
                        .toList());
    }
}
