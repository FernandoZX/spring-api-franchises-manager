package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest;

import com.fernandozx.franchisemanager.application.port.in.product.*;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.dto.*;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper.ProductRestMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Crear y listar cuelgan de la sucursal ({@code /branches/{branchId}/products});
 * leer, editar y borrar operan sobre el producto por su id ({@code /products/{id}}).
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ProductController {

    private final CreateProductUseCase createProductUseCase;
    private final UpdateProductUseCase updateProductUseCase;
    private final DeleteProductUseCase deleteProductUseCase;
    private final GetProductUseCase getProductUseCase;
    private final ListProductUseCase listProductUseCase;
    private final GetTopStockProductsUseCase getTopStockProductsUseCase;
    private final ProductRestMapper productRestMapper;

    @PostMapping("/branches/{branchId}/products")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ProductResponse> create(@PathVariable UUID branchId,
                                        @Valid @RequestBody ProductRequest request) {
        return createProductUseCase.createProduct(productRestMapper.toDomain(branchId, request))
                .map(productRestMapper::toResponse);
    }

    @GetMapping("/branches/{branchId}/products")
    public Flux<ProductResponse> listByBranch(@PathVariable UUID branchId,
                                              @RequestParam(defaultValue = "0") @Min(value = 0, message = "page cannot be negative") int page,
                                              @RequestParam(defaultValue = "20") @Min(value = 1, message = "size must be at least 1")
                                                  @Max(value = 100, message = "size cannot exceed 100") int size) {
        return listProductUseCase.getProductsByBranch(branchId, page, size)
                .map(productRestMapper::toResponse);
    }

    @DeleteMapping("/branches/{branchId}/products/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> deleteFromBranch(@PathVariable UUID branchId, @PathVariable UUID productId) {
        return deleteProductUseCase.deleteProductFromBranch(branchId, productId);
    }

    /** La franquicia con sus sucursales, cada una con su producto de más stock. */
    @GetMapping("/franchises/{franchiseId}/products/top-stock")
    public Mono<TopStockProductResponse> topStockByFranchise(@PathVariable UUID franchiseId) {
        return getTopStockProductsUseCase.getTopStockProductsByFranchise(franchiseId)
                .map(productRestMapper::toResponse);
    }

    /**
     * Sin id de franquicia: una página de franquicias (orden por nombre), cada una con sus sucursales
     * y el producto de más stock de cada sucursal.
     */
    @GetMapping("/franchises/products/max-stock")
    public Mono<TopStockProductResponse> maxStock(
            @RequestParam(defaultValue = "0") @Min(value = 0, message = "page cannot be negative") int page,
            @RequestParam(defaultValue = "20") @Min(value = 1, message = "size must be at least 1")
            @Max(value = 100, message = "size cannot exceed 100") int size) {
        return getTopStockProductsUseCase.getTopStockProducts(page, size)
                .collectList()
                .map(productRestMapper::toResponse);
    }

    @GetMapping("/products/{id}")
    public Mono<ProductResponse> get(@PathVariable UUID id) {
        return getProductUseCase.getProduct(id)
                .map(productRestMapper::toResponse);
    }

    @PutMapping("/products/{id}/name")
    public Mono<ProductResponse> updateProductName(@PathVariable UUID id,
                                                   @Valid @RequestBody ProductNameRequest request) {
        return updateProductUseCase.updateProduct(id, productRestMapper.toDomain(request))
                .map(productRestMapper::toResponse);
    }

    @PutMapping("/products/{id}/stock")
    public Mono<ProductResponse> updateProductStock(@PathVariable UUID id,
                                        @Valid @RequestBody ProductStockRequest request) {
        return updateProductUseCase.updateProduct(id, productRestMapper.toDomain(request))
                .map(productRestMapper::toResponse);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> delete(@PathVariable UUID id) {
        return deleteProductUseCase.deleteProduct(id);
    }
}
