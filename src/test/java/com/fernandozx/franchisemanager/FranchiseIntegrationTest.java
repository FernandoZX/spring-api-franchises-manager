package com.fernandozx.franchisemanager;

import org.bson.BsonBinarySubType;
import org.bson.BsonDocument;
import org.bson.Document;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba de extremo a extremo contra un Mongo real (Testcontainers):
 * HTTP -> controlador -> servicio -> adaptador -> Mongo, con migraciones aplicadas.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.seed.enabled=false")
class FranchiseIntegrationTest {

    private static final String BASE = "/api/v1/franchises";

    @Autowired
    private Environment environment;

    @Autowired
    private ReactiveMongoTemplate mongoTemplate;

    private WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + environment.getProperty("local.server.port"))
                .build();
    }

    private String uniqueName() {
        return "franchise-" + UUID.randomUUID();
    }

    private UUID create(String name) {
        String id = client.post().uri(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", name))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(Map.class)
                .returnResult()
                .getResponseBody()
                .get("id")
                .toString();
        return UUID.fromString(id);
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> page(String query) {
        return client.get().uri(BASE + "?" + query)
                .exchange()
                .expectStatus().isOk()
                .expectBodyList(Map.class)
                .returnResult()
                .getResponseBody()
                .stream()
                .map(item -> (Map<String, Object>) item)
                .toList();
    }

    @Test
    void list_paginatesSortedByNameWithoutOverlap() {
        for (int i = 0; i < 3; i++) {
            create(uniqueName());
        }

        List<Map<String, Object>> first = page("page=0&size=2");
        List<Map<String, Object>> second = page("page=1&size=2");

        assertThat(first).hasSize(2);
        assertThat(second).isNotEmpty().hasSizeLessThanOrEqualTo(2);

        // Orden estable por nombre: dentro de la página y entre páginas consecutivas
        List<String> names = Stream.concat(first.stream(), second.stream())
                .map(item -> (String) item.get("name"))
                .toList();
        assertThat(names).isSorted();

        // Ninguna franquicia aparece en dos páginas
        Set<Object> firstIds = first.stream().map(item -> item.get("id")).collect(Collectors.toSet());
        assertThat(second).extracting(item -> item.get("id")).doesNotContainAnyElementsOf(firstIds);
    }

    @Test
    void list_returns400ForSizeAboveLimit() {
        client.get().uri(BASE + "?size=101")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void fullLifecycle_createGetUpdateListDelete() {
        String name = uniqueName();
        UUID id = create(name);

        client.get().uri(BASE + "/{id}", id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo(name)
                .jsonPath("$.branches").doesNotExist();

        String renamed = uniqueName();
        client.put().uri(BASE + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", renamed))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(id.toString())
                .jsonPath("$.name").isEqualTo(renamed);

        // size=100 (el máximo): otras pruebas comparten la base y la página por defecto es de 20
        client.get().uri(BASE + "?size=100")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.id == '" + id + "')].name").isEqualTo(renamed);

        client.delete().uri(BASE + "/{id}", id)
                .exchange()
                .expectStatus().isNoContent();

        client.get().uri(BASE + "/{id}", id)
                .exchange()
                .expectStatus().isNotFound();

        client.delete().uri(BASE + "/{id}", id)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void create_returns409WhenNameAlreadyExists() {
        String name = uniqueName();
        create(name);

        client.post().uri(BASE)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", name))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Duplicate resource");
    }

    @Test
    void update_returns409WhenNameBelongsToAnotherFranchise() {
        String taken = uniqueName();
        create(taken);
        UUID other = create(uniqueName());

        client.put().uri(BASE + "/{id}", other)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", taken))
                .exchange()
                .expectStatus().isEqualTo(409);
    }

    @Test
    void update_storesTheNameTrimmed() {
        UUID id = create(uniqueName());
        String renamed = uniqueName();

        client.put().uri(BASE + "/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "  " + renamed + "  "))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo(renamed);

        // La respuesta devuelve lo que hay guardado, sin recortarlo al salir: se vuelve a leer
        client.get().uri(BASE + "/{id}", id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo(renamed);
    }

    @Test
    void update_returns409WhenNameDiffersOnlyInCaseAndSpacesFromAnotherFranchise() {
        String taken = "Taken-" + UUID.randomUUID();
        create(taken);
        String original = uniqueName();
        UUID other = create(original);

        client.put().uri(BASE + "/{id}", other)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", "  " + taken.toLowerCase() + "  "))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.title").isEqualTo("Duplicate resource");

        // El rechazo no cambia el nombre
        client.get().uri(BASE + "/{id}", other)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo(original);
    }

    @Test
    void update_returns404WhenFranchiseDoesNotExist() {
        client.put().uri(BASE + "/{id}", UUID.randomUUID())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("name", uniqueName()))
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void create_storesIdAsStandardUuidBinary() {
        String name = uniqueName();
        UUID id = create(name);

        Mono<BsonDocument> raw = mongoTemplate.getCollection("franchises")
                .flatMap(collection -> Mono.from(collection
                        .withDocumentClass(BsonDocument.class)
                        .find(new Document("name", name))
                        .first()));

        StepVerifier.create(raw)
                .assertNext(document -> {
                    assertThat(document.get("_id").isBinary()).isTrue();
                    assertThat(document.getBinary("_id").getType())
                            .isEqualTo(BsonBinarySubType.UUID_STANDARD.getValue());
                    assertThat(document.getBinary("_id").asUuid()).isEqualTo(id);
                })
                .verifyComplete();
    }
}
