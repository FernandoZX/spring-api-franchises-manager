package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.ProductNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceNotAssociatedException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepositoryPort productRepositoryPort;

    @Mock
    private BranchRepositoryPort branchRepositoryPort;

    private ProductService service;

    private final UUID id = UUID.randomUUID();
    private final UUID branchId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new ProductService(productRepositoryPort, branchRepositoryPort);
    }

    private Product product(UUID id, UUID branchId, String name, int stock) {
        return Product.builder().id(id).branchId(branchId).name(name).stock(stock).build();
    }

    private void branchExists() {
        when(branchRepositoryPort.findById(branchId))
                .thenReturn(Mono.just(Branch.builder().id(branchId).franchiseId(UUID.randomUUID()).name("Main").build()));
    }

    @Test
    void createProduct_assignsIdAndCreatesWhenBranchExists() {
        branchExists();
        when(productRepositoryPort.create(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.createProduct(product(null, branchId, "Burger", 5)))
                .assertNext(saved -> {
                    assertThat(saved.getId()).isNotNull();
                    assertThat(saved.getBranchId()).isEqualTo(branchId);
                })
                .verifyComplete();
    }

    @Test
    void createProduct_failsWithBranchNotFoundAndDoesNotCreate() {
        when(branchRepositoryPort.findById(branchId)).thenReturn(Mono.empty());

        StepVerifier.create(service.createProduct(product(null, branchId, "Burger", 5)))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(BranchNotFoundException.class)
                        .hasMessageContaining(branchId.toString()))
                .verify();

        verify(productRepositoryPort, never()).create(any());
    }

    @Test
    void createProduct_propagatesAlreadyExistsInBranch() {
        branchExists();
        when(productRepositoryPort.create(any()))
                .thenReturn(Mono.error(new ProductAlreadyExistsException("taken")));

        StepVerifier.create(service.createProduct(product(null, branchId, "Burger", 5)))
                .expectError(ProductAlreadyExistsException.class)
                .verify();
    }

    @Test
    void getProductsByBranch_emitsProductsOfExistingBranch() {
        branchExists();
        when(productRepositoryPort.findByBranchId(branchId))
                .thenReturn(Flux.just(product(UUID.randomUUID(), branchId, "A", 1), product(UUID.randomUUID(), branchId, "B", 2)));

        StepVerifier.create(service.getProductsByBranch(branchId).map(Product::getName))
                .expectNext("A", "B")
                .verifyComplete();
    }

    @Test
    void getProductsByBranchPaged_delegatesPageAndSizeToRepository() {
        branchExists();
        when(productRepositoryPort.findByBranchId(branchId, 2, 5))
                .thenReturn(Flux.just(product(UUID.randomUUID(), branchId, "A", 1), product(UUID.randomUUID(), branchId, "B", 2)));

        StepVerifier.create(service.getProductsByBranch(branchId, 2, 5).map(Product::getName))
                .expectNext("A", "B")
                .verifyComplete();

        verify(productRepositoryPort).findByBranchId(branchId, 2, 5);
        verify(productRepositoryPort, never()).findByBranchId(branchId);
    }

    @Test
    void getProductsByBranchPaged_completesEmptyWhenPageHasNoData() {
        branchExists();
        when(productRepositoryPort.findByBranchId(branchId, 9, 20)).thenReturn(Flux.empty());

        StepVerifier.create(service.getProductsByBranch(branchId, 9, 20))
                .verifyComplete();
    }

    @Test
    void getProductsByBranchPaged_failsWhenBranchDoesNotExist() {
        when(branchRepositoryPort.findById(branchId)).thenReturn(Mono.empty());

        StepVerifier.create(service.getProductsByBranch(branchId, 0, 20))
                .expectError(BranchNotFoundException.class)
                .verify();

        verify(productRepositoryPort, never()).findByBranchId(any(), anyInt(), anyInt());
    }

    @Test
    void getProductsByBranch_failsWhenBranchDoesNotExist() {
        when(branchRepositoryPort.findById(branchId)).thenReturn(Mono.empty());

        StepVerifier.create(service.getProductsByBranch(branchId))
                .expectError(BranchNotFoundException.class)
                .verify();

        verify(productRepositoryPort, never()).findByBranchId(any());
    }

    @Test
    void getProduct_failsWithNotFoundContainingId() {
        when(productRepositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.getProduct(id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductNotFoundException.class)
                        .hasMessageContaining(id.toString()))
                .verify();
    }

    @Test
    void updateProduct_changesNameAndStockAndKeepsIdAndBranch() {
        when(productRepositoryPort.findById(id)).thenReturn(Mono.just(product(id, branchId, "Old", 1)));
        when(productRepositoryPort.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        // El branchId de la petición se ignora: un producto no cambia de sucursal al editarlo
        StepVerifier.create(service.updateProduct(id, product(null, UUID.randomUUID(), "New", 9)))
                .assertNext(updated -> {
                    assertThat(updated.getId()).isEqualTo(id);
                    assertThat(updated.getBranchId()).isEqualTo(branchId);
                    assertThat(updated.getName()).isEqualTo("New");
                    assertThat(updated.getStock()).isEqualTo(9);
                })
                .verifyComplete();
    }

    @Test
    void updateProduct_onlyName_keepsExistingStock() {
        when(productRepositoryPort.findById(id)).thenReturn(Mono.just(product(id, branchId, "Old", 7)));
        when(productRepositoryPort.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.updateProduct(id, Product.builder().name("New").build()))
                .assertNext(updated -> {
                    assertThat(updated.getName()).isEqualTo("New");
                    assertThat(updated.getStock()).isEqualTo(7);
                })
                .verifyComplete();
    }

    @Test
    void updateProduct_onlyStock_keepsExistingName() {
        when(productRepositoryPort.findById(id)).thenReturn(Mono.just(product(id, branchId, "Old", 7)));
        when(productRepositoryPort.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.updateProduct(id, Product.builder().stock(0).build()))
                .assertNext(updated -> {
                    assertThat(updated.getName()).isEqualTo("Old");
                    assertThat(updated.getStock()).isEqualTo(0);
                })
                .verifyComplete();
    }

    @Test
    void updateProduct_failsWithNotFoundAndDoesNotSave() {
        when(productRepositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.updateProduct(id, product(null, branchId, "New", 9)))
                .expectError(ProductNotFoundException.class)
                .verify();

        verify(productRepositoryPort, never()).save(any());
    }

    @Test
    void deleteProduct_completesWhenDeleted() {
        when(productRepositoryPort.delete(id)).thenReturn(Mono.just(true));

        StepVerifier.create(service.deleteProduct(id))
                .verifyComplete();
    }

    @Test
    void deleteProductFromBranch_deletesWhenProductBelongsToBranch() {
        when(productRepositoryPort.findById(id)).thenReturn(Mono.just(product(id, branchId, "Burger", 5)));
        when(productRepositoryPort.delete(id)).thenReturn(Mono.just(true));

        StepVerifier.create(service.deleteProductFromBranch(branchId, id))
                .verifyComplete();
    }

    @Test
    void deleteProductFromBranch_failsWithNotAssociatedWhenProductBelongsToAnotherBranch() {
        when(productRepositoryPort.findById(id)).thenReturn(Mono.just(product(id, UUID.randomUUID(), "Burger", 5)));

        StepVerifier.create(service.deleteProductFromBranch(branchId, id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ResourceNotAssociatedException.class)
                        .hasMessageContaining(id.toString())
                        .hasMessageContaining(branchId.toString()))
                .verify();

        verify(productRepositoryPort, never()).delete(any());
    }

    @Test
    void deleteProductFromBranch_failsWithNotFoundWhenProductMissing() {
        when(productRepositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.deleteProductFromBranch(branchId, id))
                .expectError(ProductNotFoundException.class)
                .verify();

        verify(productRepositoryPort, never()).delete(any());
    }

    @Test
    void deleteProduct_failsWithNotFoundWhenNothingDeleted() {
        when(productRepositoryPort.delete(id)).thenReturn(Mono.just(false));

        StepVerifier.create(service.deleteProduct(id))
                .expectError(ProductNotFoundException.class)
                .verify();
    }
}
