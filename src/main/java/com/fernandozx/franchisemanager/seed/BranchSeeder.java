package com.fernandozx.franchisemanager.seed;

import com.fernandozx.franchisemanager.application.port.in.branch.CreateBranchUseCase;
import com.fernandozx.franchisemanager.application.port.in.branch.ListBranchUseCase;
import com.fernandozx.franchisemanager.application.port.in.franchise.ListFranchiseUseCase;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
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
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Carga sucursales de prueba en las franquicias sembradas por {@link FranchiseSeeder}.
 * Se activa con {@code app.seed.enabled=true} y corre después de las franquicias.
 * Es idempotente: no repite una sucursal que la franquicia ya tiene con ese nombre.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class BranchSeeder {

    private static final Duration TIMEOUT = Duration.ofSeconds(60);

    private final ListFranchiseUseCase listFranchiseUseCase;
    private final ListBranchUseCase listBranchUseCase;
    private final CreateBranchUseCase createBranchUseCase;

    /** Siembra las sucursales al arrancar y registra cuántas creó. */
    @EventListener(ApplicationReadyEvent.class)
    @Order(2)
    public void onApplicationReady() {
        Long created = seed().block(TIMEOUT);
        log.info("Branch seeder: {} created", created);
    }

    /** @return cuántas sucursales se crearon; solo recorre las franquicias sembradas, nunca las del usuario */
    Mono<Long> seed() {
        return listFranchiseUseCase.getAllFranchises()
                .filter(franchise -> FranchiseSeeder.FRANCHISE_NAMES.contains(franchise.getName()))
                .concatMap(this::seedBranches)
                .reduce(0L, Long::sum);
    }

    /** Crea las sucursales de {@code SeedData} que la franquicia todavía no tiene. */
    private Mono<Long> seedBranches(Franchise franchise) {
        return listBranchUseCase.getBranchesByFranchise(franchise.getId())
                .map(Branch::getName)
                .collect(Collectors.toSet())
                .flatMapMany(existing -> missingBranches(franchise, existing))
                .concatMap(createBranchUseCase::createBranch)
                .count();
    }

    /** Las sucursales de prueba cuyo nombre no está en {@code existing}. */
    private Flux<Branch> missingBranches(Franchise franchise, Set<String> existing) {
        return Flux.fromIterable(SeedData.BRANCH_NAMES)
                .filter(name -> !existing.contains(name))
                .map(name -> Branch.builder()
                        .franchiseId(franchise.getId())
                        .name(name)
                        .build());
    }
}
