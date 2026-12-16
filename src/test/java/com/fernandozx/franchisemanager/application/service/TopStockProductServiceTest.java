package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.domain.model.Product;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TopStockProductServiceTest {

    @Mock
    private FranchiseRepositoryPort franchiseRepositoryPort;

    @Mock
    private BranchRepositoryPort branchRepositoryPort;

    @Mock
    private ProductRepositoryPort productRepositoryPort;

    private TopStockProductService service;

    private final UUID franchiseId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new TopStockProductService(franchiseRepositoryPort, branchRepositoryPort, productRepositoryPort);
    }

    private Branch branch(String name) {
        return Branch.builder().id(UUID.randomUUID()).franchiseId(franchiseId).name(name).build();
    }

    private Product product(Branch branch, String name, int stock) {
        return Product.builder().id(UUID.randomUUID()).branchId(branch.getId()).name(name).stock(stock).build();
    }

    private void franchiseExists() {
        when(franchiseRepositoryPort.findById(franchiseId))
                .thenReturn(Mono.just(Franchise.builder().id(franchiseId).name("Acme").build()));
    }

    @Test
    void emitsAllProductsOfEachBranchInTheOrderGivenByTheRepository() {
        franchiseExists();
        Branch north = branch("North");
        Branch south = branch("South");
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.just(north, south));
        // El repositorio ya entrega cada lista de mayor a menor stock
        when(productRepositoryPort.findByBranchIdOrderByStockDesc(north.getId()))
                .thenReturn(Flux.just(product(north, "Burger", 40), product(north, "Fries", 10)));
        when(productRepositoryPort.findByBranchIdOrderByStockDesc(south.getId()))
                .thenReturn(Flux.just(product(south, "Pizza", 12)));

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId))
                .assertNext(top -> {
                    assertThat(top.getFranchise().getId()).isEqualTo(franchiseId);
                    assertThat(top.getFranchise().getName()).isEqualTo("Acme");
                    assertThat(top.getFranchise().getBranches()).extracting(Branch::getName)
                            .containsExactly("North", "South");

                    Branch first = top.getFranchise().getBranches().get(0);
                    assertThat(first.getProducts()).extracting(Product::getName).containsExactly("Burger", "Fries");
                    assertThat(first.getProducts()).extracting(Product::getStock).containsExactly(40, 10);

                    Branch second = top.getFranchise().getBranches().get(1);
                    assertThat(second.getProducts()).extracting(Product::getName).containsExactly("Pizza");
                })
                .verifyComplete();
    }

    @Test
    void keepsBranchOrderEvenWhenTheFirstBranchAnswersLater() {
        franchiseExists();
        Branch north = branch("North");
        Branch south = branch("South");
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.just(north, south));
        when(productRepositoryPort.findByBranchIdOrderByStockDesc(north.getId()))
                .thenReturn(Flux.just(product(north, "Burger", 40)).delayElements(Duration.ofMillis(50)));
        when(productRepositoryPort.findByBranchIdOrderByStockDesc(south.getId()))
                .thenReturn(Flux.just(product(south, "Pizza", 12)));

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId)
                        .map(top -> top.getFranchise().getBranches().stream().map(Branch::getName).toList()))
                .expectNext(List.of("North", "South"))
                .verifyComplete();
    }

    @Test
    void includesBranchesWithoutProductsWithAnEmptyList() {
        franchiseExists();
        Branch withProducts = branch("North");
        Branch empty = branch("Empty");
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.just(empty, withProducts));
        when(productRepositoryPort.findByBranchIdOrderByStockDesc(empty.getId())).thenReturn(Flux.empty());
        when(productRepositoryPort.findByBranchIdOrderByStockDesc(withProducts.getId()))
                .thenReturn(Flux.just(product(withProducts, "Burger", 1)));

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId))
                .assertNext(top -> {
                    assertThat(top.getFranchise().getBranches()).extracting(Branch::getName)
                            .containsExactly("Empty", "North");
                    assertThat(top.getFranchise().getBranches().get(0).getProducts()).isEmpty();
                    assertThat(top.getFranchise().getBranches().get(1).getProducts()).hasSize(1);
                })
                .verifyComplete();
    }

    @Test
    void emitsFranchiseWithoutBranchesWhenItHasNone() {
        franchiseExists();
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.empty());

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId))
                .assertNext(top -> {
                    assertThat(top.getFranchise().getName()).isEqualTo("Acme");
                    assertThat(top.getFranchise().getBranches()).isEmpty();
                })
                .verifyComplete();
    }

    @Test
    void allFranchises_emitsEachFranchiseOfThePageWithAllTheProductsOfItsBranches() {
        UUID otherFranchiseId = UUID.randomUUID();
        Franchise acme = Franchise.builder().id(franchiseId).name("Acme").build();
        Franchise zeta = Franchise.builder().id(otherFranchiseId).name("Zeta").build();
        when(franchiseRepositoryPort.findAll(2, 5)).thenReturn(Flux.just(acme, zeta));

        Branch north = branch("North");
        Branch east = Branch.builder().id(UUID.randomUUID()).franchiseId(otherFranchiseId).name("East").build();
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.just(north));
        when(branchRepositoryPort.findByFranchiseId(otherFranchiseId)).thenReturn(Flux.just(east));
        when(productRepositoryPort.findByBranchIdOrderByStockDesc(north.getId()))
                .thenReturn(Flux.just(product(north, "Burger", 40), product(north, "Fries", 10))
                        .delayElements(Duration.ofMillis(20)));
        when(productRepositoryPort.findByBranchIdOrderByStockDesc(east.getId()))
                .thenReturn(Flux.just(product(east, "Pizza", 12)));

        StepVerifier.create(service.getTopStockProducts(2, 5))
                .assertNext(top -> {
                    assertThat(top.getFranchise().getName()).isEqualTo("Acme");
                    assertThat(top.getFranchise().getBranches().get(0).getProducts())
                            .extracting(Product::getName).containsExactly("Burger", "Fries");
                })
                .assertNext(top -> {
                    assertThat(top.getFranchise().getName()).isEqualTo("Zeta");
                    assertThat(top.getFranchise().getBranches().get(0).getProducts().get(0).getStock()).isEqualTo(12);
                })
                .verifyComplete();

        verify(franchiseRepositoryPort).findAll(2, 5);
    }

    @Test
    void allFranchises_emitsFranchiseWithEmptyBranchWhenItHasNoProducts() {
        Franchise acme = Franchise.builder().id(franchiseId).name("Acme").build();
        Branch empty = branch("Empty");
        when(franchiseRepositoryPort.findAll(0, 20)).thenReturn(Flux.just(acme));
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.just(empty));
        when(productRepositoryPort.findByBranchIdOrderByStockDesc(empty.getId())).thenReturn(Flux.empty());

        StepVerifier.create(service.getTopStockProducts(0, 20))
                .assertNext(top -> {
                    assertThat(top.getFranchise().getBranches()).hasSize(1);
                    assertThat(top.getFranchise().getBranches().get(0).getProducts()).isEmpty();
                })
                .verifyComplete();
    }

    @Test
    void allFranchises_completesEmptyWhenPageHasNoFranchises() {
        when(franchiseRepositoryPort.findAll(9, 20)).thenReturn(Flux.empty());

        StepVerifier.create(service.getTopStockProducts(9, 20))
                .verifyComplete();

        verify(branchRepositoryPort, never()).findByFranchiseId(any());
    }

    @Test
    void failsWithNotFoundWhenFranchiseDoesNotExist() {
        when(franchiseRepositoryPort.findById(franchiseId)).thenReturn(Mono.empty());

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId))
                .expectError(FranchiseNotFoundException.class)
                .verify();

        verify(branchRepositoryPort, never()).findByFranchiseId(any());
    }
}
