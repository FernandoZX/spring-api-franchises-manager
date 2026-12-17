package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.ProductNotFoundException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.BranchTopProduct;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.domain.model.Product;
import com.fernandozx.franchisemanager.domain.model.TopProductRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepositoryPort productRepositoryPort;

    @Mock
    private BranchRepositoryPort branchRepositoryPort;

    @Mock
    private FranchiseRepositoryPort franchiseRepositoryPort;

    private final DirectTransactionRunner transactionRunner = new DirectTransactionRunner();

    private ProductService service;

    private final UUID id = UUID.randomUUID();
    private final UUID branchId = UUID.randomUUID();
    private final UUID franchiseId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new ProductService(productRepositoryPort, branchRepositoryPort, franchiseRepositoryPort,
                transactionRunner);
    }

    private Product product(UUID id, UUID branchId, String name, int stock) {
        return Product.builder().id(id).branchId(branchId).name(name).stock(stock).build();
    }

    private Branch branch() {
        return Branch.builder().id(branchId).franchiseId(UUID.randomUUID()).name("Main").build();
    }

    private void branchExists() {
        when(branchRepositoryPort.findById(branchId))
                .thenReturn(Mono.just(Branch.builder().id(branchId).franchiseId(UUID.randomUUID()).name("Main").build()));
    }

    @Test
    void createProduct_assignsIdIncrementsCounterAndCreatesInOneTransaction() {
        when(branchRepositoryPort.incrementProductCount(branchId, 1)).thenReturn(Mono.just(branch()));
        when(productRepositoryPort.create(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.createProduct(product(null, branchId, "Burger", 5)))
                .assertNext(saved -> {
                    assertThat(saved.id()).isNotNull();
                    assertThat(saved.branchId()).isEqualTo(branchId);
                    assertThat(saved.name()).isEqualTo("Burger");
                    assertThat(saved.stock()).isEqualTo(5);
                })
                .verifyComplete();

        verify(branchRepositoryPort).incrementProductCount(branchId, 1);
        verify(productRepositoryPort).create(any());
        assertThat(transactionRunner.calls()).isEqualTo(1);
    }

    @Test
    void createProduct_failsWithBranchNotFoundAndDoesNotCreate() {
        when(branchRepositoryPort.incrementProductCount(branchId, 1)).thenReturn(Mono.empty());

        StepVerifier.create(service.createProduct(product(null, branchId, "Burger", 5)))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(BranchNotFoundException.class)
                        .hasMessageContaining(branchId.toString()))
                .verify();

        verify(productRepositoryPort, never()).create(any());
    }

    @Test
    void createProduct_doesNotMutateTheReceivedProduct() {
        when(branchRepositoryPort.incrementProductCount(branchId, 1)).thenReturn(Mono.just(branch()));
        when(productRepositoryPort.create(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        Product received = product(null, branchId, "Burger", 5);

        StepVerifier.create(service.createProduct(received))
                .assertNext(saved -> {
                    assertThat(saved.id()).isNotNull();
                    assertThat(saved.stock()).isEqualTo(5);
                })
                .verifyComplete();

        assertThat(received.id()).isNull();
    }

    @Test
    void createProduct_propagatesAlreadyExistsInBranch() {
        when(branchRepositoryPort.incrementProductCount(branchId, 1)).thenReturn(Mono.just(branch()));
        when(productRepositoryPort.create(any()))
                .thenReturn(Mono.error(new ProductAlreadyExistsException("taken")));

        StepVerifier.create(service.createProduct(product(null, branchId, "Burger", 5)))
                .expectError(ProductAlreadyExistsException.class)
                .verify();
    }

    @Test
    void getProductsByBranchPaged_delegatesPageAndSizeToRepository() {
        branchExists();
        when(productRepositoryPort.findByBranchId(branchId, 2, 5))
                .thenReturn(Flux.just(product(UUID.randomUUID(), branchId, "A", 1), product(UUID.randomUUID(), branchId, "B", 2)));

        StepVerifier.create(service.getProductsByBranch(branchId, 2, 5).map(Product::name))
                .expectNext("A", "B")
                .verifyComplete();

        verify(productRepositoryPort).findByBranchId(branchId, 2, 5);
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
    void getProduct_failsWithNotFoundContainingId() {
        when(productRepositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.getProduct(id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductNotFoundException.class)
                        .hasMessageContaining(id.toString()))
                .verify();
    }

    @Test
    void updateName_delegatesToRepositoryAndReturnsUpdatedProduct() {
        when(productRepositoryPort.updateName(id, "New")).thenReturn(Mono.just(product(id, branchId, "New", 7)));

        StepVerifier.create(service.updateName(id, "New"))
                .assertNext(updated -> {
                    assertThat(updated.id()).isEqualTo(id);
                    assertThat(updated.branchId()).isEqualTo(branchId);
                    assertThat(updated.name()).isEqualTo("New");
                    assertThat(updated.stock()).isEqualTo(7);
                })
                .verifyComplete();

        // Una sola llamada al puerto: ni findById, ni save, ni updateStock
        verify(productRepositoryPort).updateName(id, "New");
        verifyNoMoreInteractions(productRepositoryPort);
    }

    @Test
    void updateName_failsWithNotFoundWhenRepositoryEmitsNothing() {
        when(productRepositoryPort.updateName(id, "New")).thenReturn(Mono.empty());

        StepVerifier.create(service.updateName(id, "New"))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductNotFoundException.class)
                        .hasMessageContaining(id.toString()))
                .verify();

        verify(productRepositoryPort).updateName(id, "New");
        verifyNoMoreInteractions(productRepositoryPort);
    }

    @Test
    void updateName_propagatesAlreadyExists() {
        when(productRepositoryPort.updateName(id, "Taken"))
                .thenReturn(Mono.error(new ProductAlreadyExistsException("taken")));

        StepVerifier.create(service.updateName(id, "Taken"))
                .expectError(ProductAlreadyExistsException.class)
                .verify();
    }

    @Test
    void updateStock_delegatesToRepositoryAndReturnsUpdatedProduct() {
        when(productRepositoryPort.updateStock(id, 0)).thenReturn(Mono.just(product(id, branchId, "Old", 0)));

        StepVerifier.create(service.updateStock(id, 0))
                .assertNext(updated -> {
                    assertThat(updated.name()).isEqualTo("Old");
                    assertThat(updated.stock()).isEqualTo(0);
                })
                .verifyComplete();

        // Una sola llamada al puerto: ni findById, ni save, ni updateName
        verify(productRepositoryPort).updateStock(id, 0);
        verifyNoMoreInteractions(productRepositoryPort);
    }

    @Test
    void updateStock_failsWithNotFoundWhenRepositoryEmitsNothing() {
        when(productRepositoryPort.updateStock(id, 3)).thenReturn(Mono.empty());

        StepVerifier.create(service.updateStock(id, 3))
                .expectError(ProductNotFoundException.class)
                .verify();

        verify(productRepositoryPort).updateStock(id, 3);
        verifyNoMoreInteractions(productRepositoryPort);
    }

    @Test
    void deleteProduct_deletesDecrementsCounterInOneTransaction() {
        when(productRepositoryPort.deleteById(id)).thenReturn(Mono.just(product(id, branchId, "Burger", 5)));
        when(branchRepositoryPort.incrementProductCount(branchId, -1)).thenReturn(Mono.just(branch()));

        StepVerifier.create(service.deleteProduct(id))
                .verifyComplete();

        verify(branchRepositoryPort).incrementProductCount(branchId, -1);
        assertThat(transactionRunner.calls()).isEqualTo(1);
    }

    @Test
    void deleteProduct_failsWithNotFoundAndDoesNotTouchCounterWhenNothingDeleted() {
        when(productRepositoryPort.deleteById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.deleteProduct(id))
                .expectError(ProductNotFoundException.class)
                .verify();

        verify(branchRepositoryPort, never()).incrementProductCount(any(), anyInt());
    }

    // ---------- getTopStockProductsByFranchise ----------

    private Branch branchOfFranchise(UUID id, String name) {
        return Branch.builder().id(id).franchiseId(franchiseId).name(name).build();
    }

    private void franchiseExists() {
        when(franchiseRepositoryPort.findById(franchiseId))
                .thenReturn(Mono.just(Franchise.builder().id(franchiseId).name("Burger Planet").build()));
    }

    @Test
    void getTopStockProductsByFranchise_returnsOneProductPerBranch_skipsTheEmptyBranch_andKeepsTheBranchOrder() {
        UUID center = UUID.randomUUID();
        UUID north = UUID.randomUUID();
        UUID south = UUID.randomUUID();
        UUID burger = UUID.randomUUID();
        UUID pizza = UUID.randomUUID();
        franchiseExists();
        // El puerto de sucursales las entrega ya ordenadas por nombre; Center no tiene productos
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.just(
                branchOfFranchise(center, "Center"), branchOfFranchise(north, "North"), branchOfFranchise(south, "South")));
        // El desempate lo resuelve el puerto de productos (ver MongoProductRepositoryAdapterTest): en South,
        // Pizza y Salad tienen 7 y llega Pizza por nombre. Las filas llegan en desorden (South antes que North):
        // el orden de la respuesta lo pone el servicio, siguiendo el de las sucursales.
        when(productRepositoryPort.findTopProductPerBranch(List.of(center, north, south))).thenReturn(Flux.just(
                new TopProductRow(south, pizza, "Pizza", 7),
                new TopProductRow(north, burger, "Burger", 40)));

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId))
                .expectNext(new BranchTopProduct(north, "North", burger, "Burger", 40))
                .expectNext(new BranchTopProduct(south, "South", pizza, "Pizza", 7))
                .verifyComplete();

        // Se piden los productos de todas las sucursales, también los de la vacía
        verify(productRepositoryPort).findTopProductPerBranch(List.of(center, north, south));
    }

    @Test
    void getTopStockProductsByFranchise_returnsNothingWhenNoBranchHasProducts() {
        UUID north = UUID.randomUUID();
        UUID south = UUID.randomUUID();
        franchiseExists();
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.just(
                branchOfFranchise(north, "North"), branchOfFranchise(south, "South")));
        when(productRepositoryPort.findTopProductPerBranch(List.of(north, south))).thenReturn(Flux.empty());

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId))
                .verifyComplete();
    }

    @Test
    void getTopStockProductsByFranchise_returnsNothingWhenTheFranchiseHasNoBranches() {
        franchiseExists();
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.empty());
        when(productRepositoryPort.findTopProductPerBranch(List.of())).thenReturn(Flux.empty());

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId))
                .verifyComplete();
    }

    @Test
    void getTopStockProductsByFranchise_failsWithFranchiseNotFoundAndDoesNotQueryBranchesOrProducts() {
        when(franchiseRepositoryPort.findById(franchiseId)).thenReturn(Mono.empty());

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(FranchiseNotFoundException.class)
                        .hasMessageContaining(franchiseId.toString()))
                .verify();

        verifyNoInteractions(branchRepositoryPort, productRepositoryPort);
    }

}
