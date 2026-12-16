package com.fernandozx.franchisemanager.seed;

import com.fernandozx.franchisemanager.application.port.in.franchise.CreateFranchiseUseCase;
import com.fernandozx.franchisemanager.domain.exception.FranchiseAlreadyExistsException;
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
import java.util.List;

/**
 * Carga franquicias de prueba para desarrollo. Se activa con {@code app.seed.enabled=true}.
 * <ul>
 *   <li>Usa el caso de uso de creación: mismas reglas que la API (UUID, índice único).</li>
 *   <li>Es idempotente: si una franquicia ya existe se omite, así que puede ejecutarse en cada arranque.</li>
 *   <li>Corre en {@link ApplicationReadyEvent}, después de que Flamingock haya creado colecciones e índices.</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(prefix = "app.seed", name = "enabled", havingValue = "true")
public class FranchiseSeeder {

    /** Nombres de las franquicias de prueba; el orden fija su posición en {@link SeedData#stockFor}. */
    static final List<String> FRANCHISE_NAMES = List.of(
            "Burger Planet",
            "Pizza Nostra",
            "Taco Fiesta",
            "Sushi Zen",
            "Café Andino",
            "Pollo Dorado",
            "Arepa House",
            "Green Bowl",
            "Dulce Tentación",
            "Mar y Tierra",
            "La Parrilla Criolla",
            "Wok Express",
            "Panadería La Espiga",
            "Helados Polar",
            "Empanadas Don Julio"
    );

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    private final CreateFranchiseUseCase createFranchiseUseCase;

    /** Siembra las franquicias al arrancar y registra cuántas creó y cuántas ya existían. */
    @EventListener(ApplicationReadyEvent.class)
    @Order(1)
    public void onApplicationReady() {
        // Bloquear aquí es correcto: corre en el hilo principal de arranque, no en un hilo de Netty.
        Long created = seed().block(TIMEOUT);
        log.info("Franchise seeder: {} created, {} already existed",
                created, FRANCHISE_NAMES.size() - created);
    }

    /** @return cuántas franquicias se crearon; las que ya existían no cuentan */
    Mono<Long> seed() {
        return Flux.fromIterable(FRANCHISE_NAMES)
                .concatMap(this::createIfAbsent)
                .reduce(0L, Long::sum);
    }

    /** Crea la franquicia; si el nombre ya existe emite 0 en lugar de fallar. */
    private Mono<Long> createIfAbsent(String name) {
        Franchise franchise = Franchise.builder()
                .name(name)
                .build();
        return createFranchiseUseCase.createFranchise(franchise)
                .map(saved -> 1L)
                .onErrorResume(FranchiseAlreadyExistsException.class, ex -> Mono.just(0L));
    }
}
