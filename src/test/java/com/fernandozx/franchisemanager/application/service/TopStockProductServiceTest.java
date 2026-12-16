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
    void emitsTopProductOfEachBranchKeepingBranchOrder() {
        franchiseExists();
        Branch north = branch("North");
        Branch south = branch("South");
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.just(north, south));
        // La primera consulta tarda más: flatMapSequential debe conservar igualmente el orden de las sucursales
        when(productRepositoryPort.findTopStockByBranchId(north.getId()))
                .thenReturn(Mono.just(product(north, "Burger", 40)).delayElement(Duration.ofMillis(50)));
        when(productRepositoryPort.findTopStockByBranchId(south.getId()))
                .thenReturn(Mono.just(product(south, "Pizza", 12)));

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId))
                .assertNext(top -> {
                    assertThat(top.branch().getName()).isEqualTo("North");
                    assertThat(top.product().getName()).isEqualTo("Burger");
                    assertThat(top.product().getStock()).isEqualTo(40);
                })
                .assertNext(top -> {
                    assertThat(top.branch().getName()).isEqualTo("South");
                    assertThat(top.product().getName()).isEqualTo("Pizza");
                })
                .verifyComplete();
    }

    @Test
    void skipsBranchesWithoutProducts() {
        franchiseExists();
        Branch withProducts = branch("North");
        Branch empty = branch("Empty");
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.just(empty, withProducts));
        when(productRepositoryPort.findTopStockByBranchId(empty.getId())).thenReturn(Mono.empty());
        when(productRepositoryPort.findTopStockByBranchId(withProducts.getId()))
                .thenReturn(Mono.just(product(withProducts, "Burger", 1)));

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId).map(top -> top.branch().getName()))
                .expectNext("North")
                .verifyComplete();
    }

    @Test
    void completesEmptyWhenFranchiseHasNoBranches() {
        franchiseExists();
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.empty());

        StepVerifier.create(service.getTopStockProductsByFranchise(franchiseId))
                .verifyComplete();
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
