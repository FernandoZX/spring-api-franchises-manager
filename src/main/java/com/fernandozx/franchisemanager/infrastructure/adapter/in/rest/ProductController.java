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

    private final ProductUseCase productUseCase;
    private final ProductRestMapper productRestMapper;

    /** Agrega un producto a la sucursal. Responde {@code 201}; {@code 404} si la sucursal no existe; {@code 409} si el nombre se repite en ella. */
    @PostMapping("/branches/{branchId}/products")
    @ResponseStatus(HttpStatus.CREATED)
    public Mono<ProductResponse> create(@PathVariable UUID branchId,
                                        @Valid @RequestBody ProductRequest request) {
        return productUseCase.createProduct(productRestMapper.toDomain(branchId, request))
                .map(productRestMapper::toResponse);
    }

    /** Lista una página de los productos de la sucursal, por nombre. {@code 404} si la sucursal no existe. */
    @GetMapping("/branches/{branchId}/products")
    public Flux<ProductResponse> listByBranch(@PathVariable UUID branchId,
                                              @RequestParam(defaultValue = "0") @Min(value = 0, message = "page cannot be negative") int page,
                                              @RequestParam(defaultValue = "20") @Min(value = 1, message = "size must be at least 1")
                                                  @Max(value = 100, message = "size cannot exceed 100") int size) {
        return productUseCase.getProductsByBranch(branchId, page, size)
                .map(productRestMapper::toResponse);
    }

    /** Obtiene un producto por id. {@code 404} si no existe. */
    @GetMapping("/products/{id}")
    public Mono<ProductResponse> get(@PathVariable UUID id) {
        return productUseCase.getProduct(id)
                .map(productRestMapper::toResponse);
    }

    /** El producto con más stock de cada sucursal de la franquicia. {@code 404} si la franquicia no existe. */
    @GetMapping("/franchises/{franchiseId}/products/top-stock")
    public Flux<TopStockProductResponse> topStockByFranchise(@PathVariable UUID franchiseId) {
        return productUseCase.getTopStockProductsByFranchise(franchiseId)
                .map(top -> new TopStockProductResponse(top.branchId(), top.branchName(),
                        top.productId(), top.productName(), top.stock()));
    }

    /** Cambia solo el nombre del producto; el stock se conserva. {@code 409} si el nombre se repite en la sucursal. */
    @PutMapping("/products/{id}/name")
    public Mono<ProductResponse> updateProductName(@PathVariable UUID id,
                                                   @Valid @RequestBody ProductNameRequest request) {
        return productUseCase.updateName(id, request.name().strip())
                .map(productRestMapper::toResponse);
    }

    /** Cambia solo el stock del producto (0 o más); el nombre se conserva. */
    @PutMapping("/products/{id}/stock")
    public Mono<ProductResponse> updateProductStock(@PathVariable UUID id,
                                        @Valid @RequestBody ProductStockRequest request) {
        return productUseCase.updateStock(id, request.stock())
                .map(productRestMapper::toResponse);
    }

    /** Elimina un producto por id. Responde {@code 204}; {@code 404} si no existe. */
    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public Mono<Void> delete(@PathVariable UUID id) {
        return productUseCase.deleteProduct(id);
    }
}
