package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest;

import com.fernandozx.franchisemanager.application.port.in.product.*;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.ProductNotFoundException;
import com.fernandozx.franchisemanager.domain.model.BranchTopProduct;
import com.fernandozx.franchisemanager.domain.model.Product;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.advice.GlobalExceptionHandler;
import com.fernandozx.franchisemanager.infrastructure.adapter.in.rest.mapper.ProductRestMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WebFluxTest(ProductController.class)
@Import({ProductRestMapper.class, GlobalExceptionHandler.class})
class ProductControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ProductUseCase productUseCase;

    private final UUID id = UUID.randomUUID();
    private final UUID branchId = UUID.randomUUID();

    private Product product(String name, int stock) {
        return Product.builder().id(id).branchId(branchId).name(name).stock(stock).build();
    }

    @Test
    void create_returns201AndTakesBranchFromPath() {
        when(productUseCase.createProduct(any())).thenReturn(Mono.just(product("Burger", 5)));

        webTestClient.post().uri("/api/v1/branches/{branchId}/products", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger", "stock", 5))
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(id.toString())
                .jsonPath("$.branchId").isEqualTo(branchId.toString())
                .jsonPath("$.name").isEqualTo("Burger")
                .jsonPath("$.stock").isEqualTo(5);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productUseCase).createProduct(captor.capture());
        assertThat(captor.getValue().branchId()).isEqualTo(branchId);
        assertThat(captor.getValue().stock()).isEqualTo(5);
    }

    @Test
    void create_returns400WhenStockNegative() {
        webTestClient.post().uri("/api/v1/branches/{branchId}/products", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger", "stock", -1))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.stock").isEqualTo("stock cannot be negative");

        verify(productUseCase, never()).createProduct(any());
    }

    @Test
    void create_returns400WhenStockIsFractional() {
        webTestClient.post().uri("/api/v1/branches/{branchId}/products", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger", "stock", 1.5))
                .exchange()
                .expectStatus().isBadRequest();

        verify(productUseCase, never()).createProduct(any());
    }

    @Test
    void create_returns400WhenStockMissing() {
        webTestClient.post().uri("/api/v1/branches/{branchId}/products", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.stock").isEqualTo("stock is required");

        verify(productUseCase, never()).createProduct(any());
    }

    @Test
    void create_returns404WhenBranchDoesNotExist() {
        when(productUseCase.createProduct(any())).thenReturn(Mono.error(new BranchNotFoundException(branchId)));

        webTestClient.post().uri("/api/v1/branches/{branchId}/products", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger", "stock", 5))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void create_returns409WhenNameAlreadyExistsInBranch() {
        when(productUseCase.createProduct(any()))
                .thenReturn(Mono.error(new ProductAlreadyExistsException("Product with name 'Burger' already exists")));

        webTestClient.post().uri("/api/v1/branches/{branchId}/products", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger", "stock", 5))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Duplicate resource");
    }

    @Test
    void listByBranch_usesDefaultPageAndSizeWhenNotProvided() {
        when(productUseCase.getProductsByBranch(branchId, 0, 20))
                .thenReturn(Flux.just(product("A", 1), product("B", 2)));

        webTestClient.get().uri("/api/v1/branches/{branchId}/products", branchId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[1].stock").isEqualTo(2);

        verify(productUseCase).getProductsByBranch(branchId, 0, 20);
    }

    @Test
    void listByBranch_passesRequestedPageAndSize() {
        when(productUseCase.getProductsByBranch(branchId, 3, 5))
                .thenReturn(Flux.just(product("A", 1)));

        webTestClient.get().uri("/api/v1/branches/{branchId}/products?page=3&size=5", branchId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1);

        verify(productUseCase).getProductsByBranch(branchId, 3, 5);
    }

    @Test
    void listByBranch_returnsEmptyArrayWhenPageHasNoData() {
        when(productUseCase.getProductsByBranch(branchId, 0, 20)).thenReturn(Flux.empty());

        webTestClient.get().uri("/api/v1/branches/{branchId}/products", branchId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "page=abc"})
    void listByBranch_returns400ForInvalidPagination(String query) {
        webTestClient.get().uri("/api/v1/branches/{branchId}/products?" + query, branchId)
                .exchange()
                .expectStatus().isBadRequest();

        verify(productUseCase, never()).getProductsByBranch(any(), anyInt(), anyInt());
    }

    @Test
    void listByBranch_returns404WhenBranchDoesNotExist() {
        when(productUseCase.getProductsByBranch(branchId, 0, 20))
                .thenReturn(Flux.error(new BranchNotFoundException(branchId)));

        webTestClient.get().uri("/api/v1/branches/{branchId}/products", branchId)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void get_returns200WhenExists() {
        when(productUseCase.getProduct(id)).thenReturn(Mono.just(product("Burger", 5)));

        webTestClient.get().uri("/api/v1/products/{id}", id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Burger");
    }

    @Test
    void get_returns404WhenMissing() {
        when(productUseCase.getProduct(id)).thenReturn(Mono.error(new ProductNotFoundException(id)));

        webTestClient.get().uri("/api/v1/products/{id}", id)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void updateName_returns200AndSendsOnlyName() {
        when(productUseCase.updateName(id, "Burger XL")).thenReturn(Mono.just(product("Burger XL", 5)));

        webTestClient.put().uri("/api/v1/products/{id}/name", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger XL"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Burger XL");

        verify(productUseCase).updateName(id, "Burger XL");
        verify(productUseCase, never()).updateStock(any(), anyInt());
    }

    @Test
    void updateName_trimsTheNameBeforeCallingTheUseCase() {
        when(productUseCase.updateName(id, "Burger XL")).thenReturn(Mono.just(product("Burger XL", 5)));

        webTestClient.put().uri("/api/v1/products/{id}/name", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "  Burger XL  "))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Burger XL");

        verify(productUseCase).updateName(id, "Burger XL");
    }

    @Test
    void updateName_returns409WhenNameTakenInBranch() {
        when(productUseCase.updateName(id, "Fries"))
                .thenReturn(Mono.error(new ProductAlreadyExistsException("taken")));

        webTestClient.put().uri("/api/v1/products/{id}/name", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Fries"))
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    void updateName_returns400WhenNameIsBlank() {
        webTestClient.put().uri("/api/v1/products/{id}/name", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", " "))
                .exchange()
                .expectStatus().isBadRequest();

        verify(productUseCase, never()).updateName(any(), any());
    }

    @Test
    void updateStock_returns200AndSendsOnlyStock() {
        when(productUseCase.updateStock(id, 20)).thenReturn(Mono.just(product("Burger", 20)));

        webTestClient.put().uri("/api/v1/products/{id}/stock", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", 20))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.stock").isEqualTo(20);

        verify(productUseCase).updateStock(id, 20);
        verify(productUseCase, never()).updateName(any(), any());
    }

    @Test
    void updateStock_returns400WhenStockIsFractional() {
        webTestClient.put().uri("/api/v1/products/{id}/stock", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", 1.5))
                .exchange()
                .expectStatus().isBadRequest();

        verify(productUseCase, never()).updateStock(any(), anyInt());
    }

    @Test
    void updateStock_returns400WhenStockIsNegative() {
        webTestClient.put().uri("/api/v1/products/{id}/stock", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", -1))
                .exchange()
                .expectStatus().isBadRequest();

        verify(productUseCase, never()).updateStock(any(), anyInt());
    }

    @Test
    void updateStock_returns404WhenProductMissing() {
        when(productUseCase.updateStock(id, 3))
                .thenReturn(Mono.error(new ProductNotFoundException(id)));

        webTestClient.put().uri("/api/v1/products/{id}/stock", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", 3))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void delete_returns204WhenDeleted() {
        when(productUseCase.deleteProduct(id)).thenReturn(Mono.empty());

        webTestClient.delete().uri("/api/v1/products/{id}", id)
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();
    }

    @Test
    void topStock_returnsFlatArrayWithTopProductPerBranch() {
        UUID franchiseId = UUID.randomUUID();
        UUID southId = UUID.randomUUID();
        UUID pizzaId = UUID.randomUUID();
        when(productUseCase.getTopStockProductsByFranchise(franchiseId))
                .thenReturn(Flux.just(
                        new BranchTopProduct(branchId, "North", id, "Burger", 40),
                        new BranchTopProduct(southId, "South", pizzaId, "Pizza", 7)));

        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/products/top-stock", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].branchId").isEqualTo(branchId.toString())
                .jsonPath("$[0].branchName").isEqualTo("North")
                .jsonPath("$[0].productId").isEqualTo(id.toString())
                .jsonPath("$[0].productName").isEqualTo("Burger")
                .jsonPath("$[0].stock").isEqualTo(40)
                .jsonPath("$[1].branchId").isEqualTo(southId.toString())
                .jsonPath("$[1].branchName").isEqualTo("South")
                .jsonPath("$[1].productId").isEqualTo(pizzaId.toString())
                .jsonPath("$[1].productName").isEqualTo("Pizza")
                .jsonPath("$[1].stock").isEqualTo(7);
    }

    @Test
    void topStock_returnsEmptyArrayWhenNoBranchHasProducts() {
        UUID franchiseId = UUID.randomUUID();
        when(productUseCase.getTopStockProductsByFranchise(franchiseId)).thenReturn(Flux.empty());

        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/products/top-stock", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(0);
    }

    @Test
    void topStock_returns404WhenFranchiseDoesNotExist() {
        UUID franchiseId = UUID.randomUUID();
        when(productUseCase.getTopStockProductsByFranchise(franchiseId))
                .thenReturn(Flux.error(new FranchiseNotFoundException(franchiseId)));

        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/products/top-stock", franchiseId)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void delete_returns404WhenMissing() {
        when(productUseCase.deleteProduct(id)).thenReturn(Mono.error(new ProductNotFoundException(id)));

        webTestClient.delete().uri("/api/v1/products/{id}", id)
                .exchange()
                .expectStatus().isNotFound();
    }
}
