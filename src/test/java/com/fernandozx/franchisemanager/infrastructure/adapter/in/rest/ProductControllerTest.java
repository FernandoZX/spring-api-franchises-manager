package com.fernandozx.franchisemanager.infrastructure.adapter.in.rest;

import com.fernandozx.franchisemanager.application.port.in.product.*;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.ProductNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceNotAssociatedException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.domain.model.FranchiseBranchTopProduct;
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

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WebFluxTest(ProductController.class)
@Import({ProductRestMapper.class, GlobalExceptionHandler.class})
class ProductControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private CreateProductUseCase createProductUseCase;
    @MockitoBean
    private UpdateProductUseCase updateProductUseCase;
    @MockitoBean
    private DeleteProductUseCase deleteProductUseCase;
    @MockitoBean
    private GetProductUseCase getProductUseCase;
    @MockitoBean
    private ListProductUseCase listProductUseCase;
    @MockitoBean
    private GetTopStockProductsUseCase getTopStockProductsUseCase;

    private final UUID id = UUID.randomUUID();
    private final UUID branchId = UUID.randomUUID();

    private Product product(String name, int stock) {
        return Product.builder().id(id).branchId(branchId).name(name).stock(stock).build();
    }

    @Test
    void create_returns201AndTakesBranchFromPath() {
        when(createProductUseCase.createProduct(any())).thenReturn(Mono.just(product("Burger", 5)));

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
        verify(createProductUseCase).createProduct(captor.capture());
        assertThat(captor.getValue().getBranchId()).isEqualTo(branchId);
        assertThat(captor.getValue().getStock()).isEqualTo(5);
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

        verify(createProductUseCase, never()).createProduct(any());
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

        verify(createProductUseCase, never()).createProduct(any());
    }

    @Test
    void create_returns404WhenBranchDoesNotExist() {
        when(createProductUseCase.createProduct(any())).thenReturn(Mono.error(new BranchNotFoundException(branchId)));

        webTestClient.post().uri("/api/v1/branches/{branchId}/products", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger", "stock", 5))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void create_returns409WhenNameAlreadyExistsInBranch() {
        when(createProductUseCase.createProduct(any()))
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
        when(listProductUseCase.getProductsByBranch(branchId, 0, 20))
                .thenReturn(Flux.just(product("A", 1), product("B", 2)));

        webTestClient.get().uri("/api/v1/branches/{branchId}/products", branchId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[1].stock").isEqualTo(2);

        verify(listProductUseCase).getProductsByBranch(branchId, 0, 20);
    }

    @Test
    void listByBranch_passesRequestedPageAndSize() {
        when(listProductUseCase.getProductsByBranch(branchId, 3, 5))
                .thenReturn(Flux.just(product("A", 1)));

        webTestClient.get().uri("/api/v1/branches/{branchId}/products?page=3&size=5", branchId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1);

        verify(listProductUseCase).getProductsByBranch(branchId, 3, 5);
    }

    @Test
    void listByBranch_returnsEmptyArrayWhenPageHasNoData() {
        when(listProductUseCase.getProductsByBranch(branchId, 0, 20)).thenReturn(Flux.empty());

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

        verify(listProductUseCase, never()).getProductsByBranch(any(), anyInt(), anyInt());
    }

    @Test
    void listByBranch_returns404WhenBranchDoesNotExist() {
        when(listProductUseCase.getProductsByBranch(branchId, 0, 20))
                .thenReturn(Flux.error(new BranchNotFoundException(branchId)));

        webTestClient.get().uri("/api/v1/branches/{branchId}/products", branchId)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void get_returns200WhenExists() {
        when(getProductUseCase.getProduct(id)).thenReturn(Mono.just(product("Burger", 5)));

        webTestClient.get().uri("/api/v1/products/{id}", id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Burger");
    }

    @Test
    void get_returns404WhenMissing() {
        when(getProductUseCase.getProduct(id)).thenReturn(Mono.error(new ProductNotFoundException(id)));

        webTestClient.get().uri("/api/v1/products/{id}", id)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void updateName_returns200AndSendsOnlyName() {
        when(updateProductUseCase.updateProduct(eq(id), any())).thenReturn(Mono.just(product("Burger XL", 5)));

        webTestClient.put().uri("/api/v1/products/{id}/name", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger XL"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Burger XL");

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(updateProductUseCase).updateProduct(eq(id), captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo("Burger XL");
        assertThat(captor.getValue().getStock()).isNull();
        assertThat(captor.getValue().getBranchId()).isNull();
    }

    @Test
    void updateName_returns409WhenNameTakenInBranch() {
        when(updateProductUseCase.updateProduct(eq(id), any()))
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

        verify(updateProductUseCase, never()).updateProduct(any(), any());
    }

    @Test
    void updateStock_returns200AndSendsOnlyStock() {
        when(updateProductUseCase.updateProduct(eq(id), any())).thenReturn(Mono.just(product("Burger", 20)));

        webTestClient.put().uri("/api/v1/products/{id}/stock", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", 20))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.stock").isEqualTo(20);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(updateProductUseCase).updateProduct(eq(id), captor.capture());
        assertThat(captor.getValue().getStock()).isEqualTo(20);
        assertThat(captor.getValue().getName()).isNull();
        assertThat(captor.getValue().getBranchId()).isNull();
    }

    @Test
    void updateStock_returns400WhenStockIsNegative() {
        webTestClient.put().uri("/api/v1/products/{id}/stock", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", -1))
                .exchange()
                .expectStatus().isBadRequest();

        verify(updateProductUseCase, never()).updateProduct(any(), any());
    }

    @Test
    void updateStock_returns404WhenProductMissing() {
        when(updateProductUseCase.updateProduct(eq(id), any()))
                .thenReturn(Mono.error(new ProductNotFoundException(id)));

        webTestClient.put().uri("/api/v1/products/{id}/stock", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", 3))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void delete_returns204WhenDeleted() {
        when(deleteProductUseCase.deleteProduct(id)).thenReturn(Mono.empty());

        webTestClient.delete().uri("/api/v1/products/{id}", id)
                .exchange()
                .expectStatus().isNoContent()
                .expectBody().isEmpty();
    }

    @Test
    void deleteFromBranch_returns204WhenDeleted() {
        when(deleteProductUseCase.deleteProductFromBranch(branchId, id)).thenReturn(Mono.empty());

        webTestClient.delete().uri("/api/v1/branches/{branchId}/products/{productId}", branchId, id)
                .exchange()
                .expectStatus().isNoContent();

        verify(deleteProductUseCase).deleteProductFromBranch(branchId, id);
    }

    @Test
    void deleteFromBranch_returns404WhenProductBelongsToAnotherBranch() {
        when(deleteProductUseCase.deleteProductFromBranch(branchId, id))
                .thenReturn(Mono.error(new ResourceNotAssociatedException("Product", id, "branch", branchId)));

        webTestClient.delete().uri("/api/v1/branches/{branchId}/products/{productId}", branchId, id)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.detail").value(detail -> assertThat(detail.toString())
                        .contains(id.toString()).contains(branchId.toString()));
    }

    @Test
    void topStock_returnsTopProductPerBranch() {
        UUID franchiseId = UUID.randomUUID();
        Branch north = Branch.builder().id(branchId).franchiseId(franchiseId).name("North")
                .products(List.of(product("Burger", 40))).build();
        Franchise franchise = Franchise.builder().id(franchiseId).name("Acme").branches(List.of(north)).build();
        when(getTopStockProductsUseCase.getTopStockProductsByFranchise(franchiseId))
                .thenReturn(Mono.just(new FranchiseBranchTopProduct(franchise)));

        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/products/top-stock", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.franchises[0].id").isEqualTo(franchiseId.toString())
                .jsonPath("$.franchises[0].name").isEqualTo("Acme")
                .jsonPath("$.franchises[0].branches.length()").isEqualTo(1)
                .jsonPath("$.franchises[0].branches[0].id").isEqualTo(branchId.toString())
                .jsonPath("$.franchises[0].branches[0].name").isEqualTo("North")
                .jsonPath("$.franchises[0].branches[0].products[0].name").isEqualTo("Burger")
                .jsonPath("$.franchises[0].branches[0].products[0].stock").isEqualTo(40);
    }

    @Test
    void topStock_returnsEmptyBranchListWhenFranchiseHasNoBranches() {
        UUID franchiseId = UUID.randomUUID();
        Franchise franchise = Franchise.builder().id(franchiseId).name("Acme").branches(List.of()).build();
        when(getTopStockProductsUseCase.getTopStockProductsByFranchise(franchiseId))
                .thenReturn(Mono.just(new FranchiseBranchTopProduct(franchise)));

        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/products/top-stock", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.franchises[0].name").isEqualTo("Acme")
                .jsonPath("$.franchises[0].branches.length()").isEqualTo(0);
    }

    @Test
    void maxStock_returnsEveryFranchiseWithoutNeedingAnId() {
        UUID otherFranchiseId = UUID.randomUUID();
        Branch north = Branch.builder().id(branchId).name("North").products(List.of(product("Burger", 40))).build();
        Franchise acme = Franchise.builder().id(UUID.randomUUID()).name("Acme").branches(List.of(north)).build();
        Franchise zeta = Franchise.builder().id(otherFranchiseId).name("Zeta").branches(List.of()).build();
        when(getTopStockProductsUseCase.getTopStockProducts(0, 20))
                .thenReturn(Flux.just(new FranchiseBranchTopProduct(acme), new FranchiseBranchTopProduct(zeta)));

        webTestClient.get().uri("/api/v1/franchises/products/max-stock")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.franchises.length()").isEqualTo(2)
                .jsonPath("$.franchises[0].name").isEqualTo("Acme")
                .jsonPath("$.franchises[0].branches[0].name").isEqualTo("North")
                .jsonPath("$.franchises[0].branches[0].products[0].name").isEqualTo("Burger")
                .jsonPath("$.franchises[0].branches[0].products[0].stock").isEqualTo(40)
                .jsonPath("$.franchises[1].id").isEqualTo(otherFranchiseId.toString())
                .jsonPath("$.franchises[1].branches.length()").isEqualTo(0);

        verify(getTopStockProductsUseCase).getTopStockProducts(0, 20);
    }

    @Test
    void maxStock_passesRequestedPageAndSize() {
        when(getTopStockProductsUseCase.getTopStockProducts(3, 5)).thenReturn(Flux.empty());

        webTestClient.get().uri("/api/v1/franchises/products/max-stock?page=3&size=5")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.franchises.length()").isEqualTo(0);

        verify(getTopStockProductsUseCase).getTopStockProducts(3, 5);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=-1", "size=0", "size=101", "page=abc"})
    void maxStock_returns400ForInvalidPagination(String query) {
        webTestClient.get().uri("/api/v1/franchises/products/max-stock?" + query)
                .exchange()
                .expectStatus().isBadRequest();

        verify(getTopStockProductsUseCase, never()).getTopStockProducts(anyInt(), anyInt());
    }

    @Test
    void topStock_returns404WhenFranchiseDoesNotExist() {
        UUID franchiseId = UUID.randomUUID();
        when(getTopStockProductsUseCase.getTopStockProductsByFranchise(franchiseId))
                .thenReturn(Mono.error(new FranchiseNotFoundException(franchiseId)));

        webTestClient.get().uri("/api/v1/franchises/{franchiseId}/products/top-stock", franchiseId)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void delete_returns404WhenMissing() {
        when(deleteProductUseCase.deleteProduct(id)).thenReturn(Mono.error(new ProductNotFoundException(id)));

        webTestClient.delete().uri("/api/v1/products/{id}", id)
                .exchange()
                .expectStatus().isNotFound();
    }
}
