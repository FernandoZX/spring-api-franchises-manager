package com.fernandozx.franchisemanager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.RepetitionInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.util.function.Tuple2;
import reactor.util.function.Tuples;

import java.time.Duration;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Extremo a extremo contra un Mongo real (Testcontainers):
 * franquicia -> sucursal -> producto por HTTP, con migraciones aplicadas.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.seed.enabled=false")
class BranchProductIntegrationTest {

    private static final String API = "/api/v1";

    /**
     * Desfase, en ms, entre el alta y el borrado en cada ronda. Positivo: el borrado sale después del alta.
     * Negativo: el alta sale después del borrado. Rota para cubrir los dos órdenes de llegada.
     */
    private static final int[] RACE_OFFSETS_MS = {-20, -8, -3, 0, 3, 8, 20};

    /** Resultados vistos por carrera, entre todas las rondas de un mismo test repetido. */
    private static final Map<String, Set<Tuple2<Integer, Integer>>> RACE_OUTCOMES = new ConcurrentHashMap<>();

    @Autowired
    private Environment environment;

    private WebTestClient client;

    /** Para lanzar dos peticiones a la vez: {@code Mono.zip} las deja en vuelo al mismo tiempo. */
    private WebClient webClient;

    @BeforeEach
    void setUp() {
        String baseUrl = "http://localhost:" + environment.getProperty("local.server.port");
        client = WebTestClient.bindToServer()
                .baseUrl(baseUrl)
                .build();
        webClient = WebClient.create(baseUrl + API);
    }

    /**
     * Lanza el alta de un hijo y el borrado de su padre casi a la vez, con un desfase que cambia de ronda
     * en ronda (de -20 a 20 ms). Sin él, casi siempre gana la misma petición y el otro orden no se ejercita.
     * Solo hay dos resultados válidos: gana el hijo (201 y borrado rechazado con 409) o gana el borrado
     * (alta rechazada con 404 y 204). En la última ronda exige haber visto los dos.
     */
    private void raceCreateAgainstParentDelete(RepetitionInfo repetition, String race,
                                               Mono<Integer> createChild, Mono<Integer> deleteParent) {
        int offset = RACE_OFFSETS_MS[(repetition.getCurrentRepetition() - 1) % RACE_OFFSETS_MS.length];
        Mono<Integer> create = offset < 0 ? Mono.delay(Duration.ofMillis(-offset)).then(createChild) : createChild;
        Mono<Integer> delete = offset > 0 ? Mono.delay(Duration.ofMillis(offset)).then(deleteParent) : deleteParent;

        Tuple2<Integer, Integer> statuses = Mono.zip(create, delete).block();

        assertThat(statuses).as("%s, desfase %d ms", race, offset)
                .isIn(Tuples.of(201, 409), Tuples.of(404, 204));

        Set<Tuple2<Integer, Integer>> seen = RACE_OUTCOMES.computeIfAbsent(race, key -> ConcurrentHashMap.newKeySet());
        seen.add(statuses);
        if (repetition.getCurrentRepetition() == repetition.getTotalRepetitions()) {
            assertThat(seen).as("resultados vistos en %s", race)
                    .containsExactlyInAnyOrder(Tuples.of(201, 409), Tuples.of(404, 204));
        }
    }

    /** Estado HTTP de la respuesta, sin lanzar excepción en 4xx/5xx. */
    private Mono<Integer> status(WebClient.RequestHeadersSpec<?> request) {
        return request.exchangeToMono(response -> response.releaseBody().thenReturn(response.statusCode().value()));
    }

    private UUID post(String uri, Map<String, Object> body, Object... vars) {
        Object id = client.post().uri(API + uri, vars)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Map.class)
                .returnResult()
                .getResponseBody()
                .get("id");
        return UUID.fromString(id.toString());
    }

    private UUID newFranchise() {
        return post("/franchises", Map.of("name", "franchise-" + UUID.randomUUID()));
    }

    private UUID newBranch() {
        return post("/franchises/{franchiseId}/branches", Map.of("name", "Main"), newFranchise());
    }

    private UUID newProduct(String name, int stock) {
        return post("/branches/{branchId}/products", Map.of("name", name, "stock", stock), newBranch());
    }

    @Test
    void fullLifecycle_franchiseBranchProduct() {
        UUID franchiseId = newFranchise();
        UUID branchId = post("/franchises/{franchiseId}/branches", Map.of("name", "Main"), franchiseId);

        client.get().uri(API + "/franchises/{franchiseId}/branches", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].id").isEqualTo(branchId.toString())
                .jsonPath("$[0].franchiseId").isEqualTo(franchiseId.toString());

        client.put().uri(API + "/branches/{id}", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Downtown"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Downtown")
                .jsonPath("$.franchiseId").isEqualTo(franchiseId.toString());

        UUID productId = post("/branches/{branchId}/products", Map.of("name", "Burger", "stock", 5), branchId);

        // Cambiar solo el stock conserva el nombre
        client.put().uri(API + "/products/{id}/stock", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("stock", 42))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.stock").isEqualTo(42)
                .jsonPath("$.name").isEqualTo("Burger")
                .jsonPath("$.branchId").isEqualTo(branchId.toString());

        // Cambiar solo el nombre conserva el stock
        client.put().uri(API + "/products/{id}/name", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger XL"))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Burger XL")
                .jsonPath("$.stock").isEqualTo(42);

        client.get().uri(API + "/branches/{branchId}/products", branchId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].stock").isEqualTo(42);

        client.delete().uri(API + "/products/{id}", productId)
                .exchange()
                .expectStatus().isNoContent();

        client.get().uri(API + "/products/{id}", productId)
                .exchange()
                .expectStatus().isNotFound();

        client.delete().uri(API + "/branches/{id}", branchId)
                .exchange()
                .expectStatus().isNoContent();

        client.get().uri(API + "/branches/{id}", branchId)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void createBranch_returns404WhenFranchiseDoesNotExist() {
        client.post().uri(API + "/franchises/{franchiseId}/branches", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Main"))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void createProduct_returns404WhenBranchDoesNotExist() {
        client.post().uri(API + "/branches/{branchId}/products", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger", "stock", 1))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void createProduct_returns409OnlyWhenNameRepeatsInSameBranch() {
        UUID franchiseId = newFranchise();
        UUID north = post("/franchises/{franchiseId}/branches", Map.of("name", "North"), franchiseId);
        UUID south = post("/franchises/{franchiseId}/branches", Map.of("name", "South"), franchiseId);
        post("/branches/{branchId}/products", Map.of("name", "Burger", "stock", 1), north);

        client.post().uri(API + "/branches/{branchId}/products", north)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "Burger", "stock", 2))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Duplicate resource");

        post("/branches/{branchId}/products", Map.of("name", "Burger", "stock", 3), south);
    }

    @Test
    void deletingParentWithChildren_returns409AndKeepsEverything() {
        UUID franchiseId = newFranchise();
        UUID branchId = post("/franchises/{franchiseId}/branches", Map.of("name", "Main"), franchiseId);
        UUID productId = post("/branches/{branchId}/products", Map.of("name", "Burger", "stock", 1), branchId);

        client.delete().uri(API + "/franchises/{id}", franchiseId)
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Resource has dependents");

        client.delete().uri(API + "/branches/{id}", branchId)
                .exchange()
                .expectStatus().isEqualTo(409);

        client.get().uri(API + "/branches/{id}", branchId).exchange().expectStatus().isOk();
        client.get().uri(API + "/products/{id}", productId).exchange().expectStatus().isOk();

        // Borrando de abajo arriba ya se puede
        client.delete().uri(API + "/products/{id}", productId).exchange().expectStatus().isNoContent();
        client.delete().uri(API + "/branches/{id}", branchId).exchange().expectStatus().isNoContent();
        client.delete().uri(API + "/franchises/{id}", franchiseId).exchange().expectStatus().isNoContent();
    }

    @Test
    void topStock_returnsTopProductPerBranch_skipsEmptyBranch_andBreaksTiesByName() {
        UUID franchiseId = newFranchise();
        UUID north = post("/franchises/{franchiseId}/branches", Map.of("name", "North"), franchiseId);
        UUID south = post("/franchises/{franchiseId}/branches", Map.of("name", "South"), franchiseId);
        // "Center" queda entre las otras por nombre y sin productos: no debe aparecer
        post("/franchises/{franchiseId}/branches", Map.of("name", "Center"), franchiseId);
        post("/branches/{branchId}/products", Map.of("name", "Fries", "stock", 10), north);
        UUID burger = post("/branches/{branchId}/products", Map.of("name", "Burger", "stock", 40), north);
        // Empate a 7 en South: gana el primero por nombre (Pizza antes que Salad)
        post("/branches/{branchId}/products", Map.of("name", "Salad", "stock", 7), south);
        UUID pizza = post("/branches/{branchId}/products", Map.of("name", "Pizza", "stock", 7), south);
        post("/branches/{branchId}/products", Map.of("name", "Water", "stock", 2), south);

        // Una fila por sucursal con productos, ordenadas por nombre de sucursal
        client.get().uri(API + "/franchises/{franchiseId}/products/top-stock", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(2)
                .jsonPath("$[0].branchId").isEqualTo(north.toString())
                .jsonPath("$[0].branchName").isEqualTo("North")
                .jsonPath("$[0].productId").isEqualTo(burger.toString())
                .jsonPath("$[0].productName").isEqualTo("Burger")
                .jsonPath("$[0].stock").isEqualTo(40)
                .jsonPath("$[1].branchId").isEqualTo(south.toString())
                .jsonPath("$[1].branchName").isEqualTo("South")
                .jsonPath("$[1].productId").isEqualTo(pizza.toString())
                .jsonPath("$[1].productName").isEqualTo("Pizza")
                .jsonPath("$[1].stock").isEqualTo(7);
    }

    @Test
    void topStock_returns404WhenFranchiseDoesNotExist() {
        client.get().uri(API + "/franchises/{franchiseId}/products/top-stock", UUID.randomUUID())
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void renameBranch_storesTheNameTrimmed() {
        UUID branchId = newBranch();

        client.put().uri(API + "/branches/{id}", branchId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "  Downtown  "))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Downtown");

        // La respuesta devuelve lo que hay guardado, sin recortarlo al salir: se vuelve a leer
        client.get().uri(API + "/branches/{id}", branchId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Downtown");
    }

    @Test
    void renameBranch_returns409WhenNameDiffersOnlyInCaseAndSpacesFromAnotherBranchOfTheFranchise() {
        UUID franchiseId = newFranchise();
        post("/franchises/{franchiseId}/branches", Map.of("name", "Downtown"), franchiseId);
        UUID uptown = post("/franchises/{franchiseId}/branches", Map.of("name", "Uptown"), franchiseId);

        client.put().uri(API + "/branches/{id}", uptown)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "  downtown  "))
                .exchange()
                .expectStatus().isEqualTo(409);

        // El rechazo no cambia el nombre
        client.get().uri(API + "/branches/{id}", uptown)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Uptown");
    }

    @Test
    void renameProduct_storesTheNameTrimmed() {
        UUID productId = newProduct("Burger", 5);

        client.put().uri(API + "/products/{id}/name", productId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "  Burger XL  "))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Burger XL")
                .jsonPath("$.stock").isEqualTo(5);

        // La respuesta devuelve lo que hay guardado, sin recortarlo al salir: se vuelve a leer
        client.get().uri(API + "/products/{id}", productId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Burger XL");
    }

    @Test
    void renameProduct_returns409WhenNameDiffersOnlyInCaseAndSpacesFromAnotherProductOfTheBranch() {
        UUID branchId = newBranch();
        post("/branches/{branchId}/products", Map.of("name", "Burger", "stock", 5), branchId);
        UUID fries = post("/branches/{branchId}/products", Map.of("name", "Fries", "stock", 3), branchId);

        client.put().uri(API + "/products/{id}/name", fries)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "  burger  "))
                .exchange()
                .expectStatus().isEqualTo(409);

        // El rechazo no cambia el nombre
        client.get().uri(API + "/products/{id}", fries)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Fries");
    }

    @Test
    void listBranches_returnsEmptyForFranchiseWithoutBranches_and404ForMissingFranchise() {
        client.get().uri(API + "/franchises/{franchiseId}/branches", newFranchise())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(0);

        client.get().uri(API + "/franchises/{franchiseId}/branches", UUID.randomUUID())
                .exchange()
                .expectStatus().isNotFound();
    }

    @RepeatedTest(20)
    void concurrentNameAndStockUpdates_keepBothChanges() {
        UUID productId = newProduct("Burger", 0);

        Mono.zip(
                        status(webClient.put().uri("/products/{id}/name", productId).bodyValue(Map.of("name", "Renamed"))),
                        status(webClient.put().uri("/products/{id}/stock", productId).bodyValue(Map.of("stock", 99))))
                .block();

        // Cada PUT es un $set de un solo campo: ninguno pisa al otro
        client.get().uri(API + "/products/{id}", productId).exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Renamed")
                .jsonPath("$.stock").isEqualTo(99);
    }

    @RepeatedTest(20)
    void updateRacingWithDelete_neverResurrectsTheProduct() {
        UUID productId = newProduct("Burger", 1);

        Integer deleteStatus = Mono.zip(
                        status(webClient.put().uri("/products/{id}/stock", productId).bodyValue(Map.of("stock", 7))),
                        status(webClient.delete().uri("/products/{id}", productId)))
                .map(Tuple2::getT2)
                .block();

        assertThat(deleteStatus).isEqualTo(204);
        // La actualización llegue antes o después del borrado, el producto no vuelve a existir
        client.get().uri(API + "/products/{id}", productId).exchange().expectStatus().isNotFound();
    }

    @RepeatedTest(20)
    void createProductRacingWithBranchDelete_neverLeavesOrphans(RepetitionInfo repetition) {
        UUID branchId = newBranch();

        raceCreateAgainstParentDelete(repetition, "product-vs-branch",
                status(webClient.post().uri("/branches/{id}/products", branchId)
                        .bodyValue(Map.of("name", "Burger", "stock", 1))),
                status(webClient.delete().uri("/branches/{id}", branchId)));
    }

    @RepeatedTest(20)
    void createBranchRacingWithFranchiseDelete_neverLeavesOrphans(RepetitionInfo repetition) {
        UUID franchiseId = newFranchise();

        raceCreateAgainstParentDelete(repetition, "branch-vs-franchise",
                status(webClient.post().uri("/franchises/{id}/branches", franchiseId)
                        .bodyValue(Map.of("name", "Main"))),
                status(webClient.delete().uri("/franchises/{id}", franchiseId)));
    }
}
