package com.fernandozx.franchisemanager.seed;

import com.fernandozx.franchisemanager.application.port.in.branch.ListBranchUseCase;
import com.fernandozx.franchisemanager.application.port.in.franchise.ListFranchiseUseCase;
import com.fernandozx.franchisemanager.application.port.in.product.CreateProductUseCase;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.domain.model.Product;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

/**
 * Carga productos de prueba en las sucursales sembradas por {@link BranchSeeder}.
 * Se activa con {@code app.seed.enabled=true} y corre después de las sucursales.
 * Es idempotente: el nombre de un producto es único dentro de su sucursal, y un
 * duplicado se omite.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class ProductSeeder {

    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    private final ListFranchiseUseCase listFranchiseUseCase;
    private final ListBranchUseCase listBranchUseCase;
    private final CreateProductUseCase createProductUseCase;

    /** Siembra los productos al arrancar y registra cuántos creó. */
    @EventListener(ApplicationReadyEvent.class)
    @Order(3)
    public void onApplicationReady() {
        Long created = seed().block(TIMEOUT);
        log.info("Product seeder: {} created", created);
    }

    /** @return cuántos productos se crearon; solo recorre las franquicias y sucursales sembradas */
    Mono<Long> seed() {
        return listFranchiseUseCase.getAllFranchises()
                .filter(franchise -> FranchiseSeeder.FRANCHISE_NAMES.contains(franchise.getName()))
                .concatMap(this::seedFranchiseProducts)
                .reduce(0L, Long::sum);
    }

    /** Siembra el catálogo de la franquicia en cada una de sus sucursales de prueba. */
    private Mono<Long> seedFranchiseProducts(Franchise franchise) {
        int franchiseIndex = FranchiseSeeder.FRANCHISE_NAMES.indexOf(franchise.getName());
        List<String> productNames = SeedData.PRODUCTS_BY_FRANCHISE.get(franchise.getName());
        return listBranchUseCase.getBranchesByFranchise(franchise.getId())
                .filter(branch -> SeedData.BRANCH_NAMES.contains(branch.getName()))
                .concatMap(branch -> seedBranchProducts(franchiseIndex, branch, productNames))
                .reduce(0L, Long::sum);
    }

    /** Crea en la sucursal los productos del catálogo, cada uno con su stock determinista. */
    private Mono<Long> seedBranchProducts(int franchiseIndex, Branch branch, List<String> productNames) {
        int branchIndex = SeedData.BRANCH_NAMES.indexOf(branch.getName());
        return Flux.range(0, productNames.size())
                .concatMap(productIndex -> createIfAbsent(Product.builder()
                        .branchId(branch.getId())
                        .name(productNames.get(productIndex))
                        .stock(SeedData.stockFor(franchiseIndex, branchIndex, productIndex))
                        .build()))
                .reduce(0L, Long::sum);
    }

    /** Crea el producto; si el nombre ya existe en la sucursal emite 0 en lugar de fallar. */
    private Mono<Long> createIfAbsent(Product product) {
        return createProductUseCase.createProduct(product)
                .map(saved -> 1L)
                .onErrorResume(ProductAlreadyExistsException.class, ex -> Mono.just(0L));
    }
}
