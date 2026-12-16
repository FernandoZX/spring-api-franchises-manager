package com.fernandozx.franchisemanager;

import com.fernandozx.franchisemanager.application.port.in.branch.ListBranchUseCase;
import com.fernandozx.franchisemanager.application.port.in.franchise.ListFranchiseUseCase;
import com.fernandozx.franchisemanager.application.port.in.product.ListProductUseCase;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Product;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Import;

import java.time.Duration;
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
    private ListFranchiseUseCase listFranchiseUseCase;
    @Autowired
    private ListBranchUseCase listBranchUseCase;
    @Autowired
    private ListProductUseCase listProductUseCase;

    @Test
    void startup_seedsFranchisesBranchesAndProducts() {
        assertThat(listFranchiseUseCase.getAllFranchises().collectList().block(TIMEOUT)).hasSize(15);

        var branches = listBranchUseCase.getBranches().collectList().block(TIMEOUT);
        assertThat(branches).hasSize(30);

        var products = listProductUseCase.getProducts().collectList().block(TIMEOUT);
        assertThat(products).hasSize(90);

        // Cada sucursal tiene sus 3 productos, y cada producto cuelga de una sucursal sembrada
        Map<UUID, Long> productsPerBranch = products.stream()
                .collect(Collectors.groupingBy(Product::getBranchId, Collectors.counting()));
        assertThat(branches).extracting(Branch::getId).containsExactlyInAnyOrderElementsOf(productsPerBranch.keySet());
        assertThat(productsPerBranch.values()).containsOnly(3L);

        // Todas las franquicias tienen sus dos sucursales
        Map<UUID, Long> branchesPerFranchise = branches.stream()
                .collect(Collectors.groupingBy(Branch::getFranchiseId, Collectors.counting()));
        assertThat(branchesPerFranchise.values()).containsOnly(2L);
    }

    @Test
    void startingAgain_doesNotDuplicateAnything() {
        context.publishEvent(new ApplicationReadyEvent(
                new SpringApplication(), new String[0], context, Duration.ZERO));

        assertThat(listFranchiseUseCase.getAllFranchises().count().block(TIMEOUT)).isEqualTo(15L);
        assertThat(listBranchUseCase.getBranches().count().block(TIMEOUT)).isEqualTo(30L);
        assertThat(listProductUseCase.getProducts().count().block(TIMEOUT)).isEqualTo(90L);
    }
}
