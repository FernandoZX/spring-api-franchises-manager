package com.fernandozx.franchisemanager;

import com.fernandozx.franchisemanager.application.port.in.branch.BranchUseCase;
import com.fernandozx.franchisemanager.application.port.in.franchise.FranchiseUseCase;
import com.fernandozx.franchisemanager.application.port.in.product.ProductUseCase;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Los tres seeders contra un Mongo real: franquicias, sucursales y productos, en ese orden,
 * y sin duplicar nada si el arranque se repite.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "app.seed.enabled=true")
class SeedersIntegrationTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @Autowired
    private ConfigurableApplicationContext context;
    @Autowired
    private FranchiseUseCase franchiseUseCase;
    @Autowired
    private BranchUseCase branchUseCase;
    @Autowired
    private ProductUseCase productUseCase;

    /** Todas las sucursales, recorriendo franquicia por franquicia con los casos de uso públicos. */
    private List<Branch> allBranches() {
        return franchiseUseCase.getAllFranchises()
                .concatMap(franchise -> branchUseCase.getBranchesByFranchise(franchise.id()))
                .collectList().block(TIMEOUT);
    }

    /** Todos los productos, recorriendo sucursal por sucursal con los casos de uso públicos. */
    private List<Product> allProducts() {
        return Flux.fromIterable(allBranches())
                .concatMap(branch -> productUseCase.getProductsByBranch(branch.id(), 0, 100))
                .collectList().block(TIMEOUT);
    }

    @Test
    void startup_seedsFranchisesBranchesAndProducts() {
        assertThat(franchiseUseCase.getAllFranchises().collectList().block(TIMEOUT)).hasSize(15);

        var branches = allBranches();
        assertThat(branches).hasSize(30);

        var products = allProducts();
        assertThat(products).hasSize(90);

        // Cada sucursal tiene sus 3 productos, y cada producto cuelga de una sucursal sembrada
        Map<UUID, Long> productsPerBranch = products.stream()
                .collect(Collectors.groupingBy(Product::branchId, Collectors.counting()));
        assertThat(branches).extracting(Branch::id).containsExactlyInAnyOrderElementsOf(productsPerBranch.keySet());
        assertThat(productsPerBranch.values()).containsOnly(3L);

        // Todas las franquicias tienen sus dos sucursales
        Map<UUID, Long> branchesPerFranchise = branches.stream()
                .collect(Collectors.groupingBy(Branch::franchiseId, Collectors.counting()));
        assertThat(branchesPerFranchise.values()).containsOnly(2L);
    }

    @Test
    void startingAgain_doesNotDuplicateAnything() {
        context.publishEvent(new ApplicationReadyEvent(
                new SpringApplication(), new String[0], context, Duration.ZERO));

        assertThat(franchiseUseCase.getAllFranchises().count().block(TIMEOUT)).isEqualTo(15L);
        assertThat(allBranches()).hasSize(30);
        assertThat(allProducts()).hasSize(90);
    }
}
