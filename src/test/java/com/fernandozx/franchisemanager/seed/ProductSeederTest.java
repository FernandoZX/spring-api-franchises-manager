package com.fernandozx.franchisemanager.seed;

import com.fernandozx.franchisemanager.application.port.in.branch.ListBranchUseCase;
import com.fernandozx.franchisemanager.application.port.in.franchise.ListFranchiseUseCase;
import com.fernandozx.franchisemanager.application.port.in.product.CreateProductUseCase;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductSeederTest {

    private static final String FRANCHISE = "Burger Planet";

    @Mock
    private ListFranchiseUseCase listFranchiseUseCase;
    @Mock
    private ListBranchUseCase listBranchUseCase;
    @Mock
    private CreateProductUseCase createProductUseCase;

    @InjectMocks
    private ProductSeeder seeder;

    private final UUID franchiseId = UUID.randomUUID();
    private final UUID branchId = UUID.randomUUID();

    private void franchiseWithBranch(String franchiseName, String branchName) {
        when(listFranchiseUseCase.getAllFranchises())
                .thenReturn(Flux.just(Franchise.builder().id(franchiseId).name(franchiseName).build()));
        when(listBranchUseCase.getBranchesByFranchise(franchiseId))
                .thenReturn(Flux.just(Branch.builder().id(branchId).franchiseId(franchiseId).name(branchName).build()));
    }

    @Test
    void seed_createsTheFranchiseCatalogInTheBranch() {
        franchiseWithBranch(FRANCHISE, SeedData.BRANCH_NAMES.get(0));
        when(createProductUseCase.createProduct(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(seeder.seed())
                .expectNext(3L)
                .verifyComplete();

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(createProductUseCase, times(3)).createProduct(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(Product::getName)
                .containsExactlyElementsOf(SeedData.PRODUCTS_BY_FRANCHISE.get(FRANCHISE));
        assertThat(captor.getAllValues())
                .extracting(Product::getBranchId)
                .containsOnly(branchId);
    }

    @Test
    void seed_usesTheDeterministicStockOfEachProduct() {
        franchiseWithBranch(FRANCHISE, SeedData.BRANCH_NAMES.get(1));
        when(createProductUseCase.createProduct(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(seeder.seed())
                .expectNext(3L)
                .verifyComplete();

        int franchiseIndex = FranchiseSeeder.FRANCHISE_NAMES.indexOf(FRANCHISE);
        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(createProductUseCase, times(3)).createProduct(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(Product::getStock)
                .containsExactly(
                        SeedData.stockFor(franchiseIndex, 1, 0),
                        SeedData.stockFor(franchiseIndex, 1, 1),
                        SeedData.stockFor(franchiseIndex, 1, 2));
    }

    @Test
    void seed_isIdempotentWhenProductsAlreadyExist() {
        franchiseWithBranch(FRANCHISE, SeedData.BRANCH_NAMES.get(0));
        when(createProductUseCase.createProduct(any()))
                .thenReturn(Mono.error(new ProductAlreadyExistsException("exists")));

        StepVerifier.create(seeder.seed())
                .expectNext(0L)
                .verifyComplete();
    }

    @Test
    void seed_ignoresBranchesThatAreNotSeedData() {
        franchiseWithBranch(FRANCHISE, "Sucursal Propia");

        StepVerifier.create(seeder.seed())
                .expectNext(0L)
                .verifyComplete();

        verify(createProductUseCase, never()).createProduct(any());
    }

    @Test
    void seed_ignoresFranchisesThatAreNotSeedData() {
        when(listFranchiseUseCase.getAllFranchises())
                .thenReturn(Flux.just(Franchise.builder().id(franchiseId).name("Franquicia Propia").build()));

        StepVerifier.create(seeder.seed())
                .expectNext(0L)
                .verifyComplete();

        verify(createProductUseCase, never()).createProduct(any());
    }

    @Test
    void seed_propagatesUnexpectedErrors() {
        franchiseWithBranch(FRANCHISE, SeedData.BRANCH_NAMES.get(0));
        when(createProductUseCase.createProduct(any()))
                .thenReturn(Mono.error(new IllegalStateException("Mongo down")));

        StepVerifier.create(seeder.seed())
                .expectError(IllegalStateException.class)
                .verify();
    }
}
