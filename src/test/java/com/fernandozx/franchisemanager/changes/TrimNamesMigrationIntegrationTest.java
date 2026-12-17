package com.fernandozx.franchisemanager.changes;

import com.fernandozx.franchisemanager.TestcontainersConfiguration;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;
import org.bson.Document;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Ejecuta {@link _0008__TrimNames} contra un Mongo real, con los índices únicos ya creados, sobre nombres
 * con espacios al borde. La API ya no los deja guardar así, de modo que se crean los documentos por HTTP y
 * se ensucia el nombre directamente en la base.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.seed.enabled=false")
class TrimNamesMigrationIntegrationTest {

    private static final String API = "/api/v1";

    @Autowired
    private Environment environment;

    @Autowired
    private MongoTemplate mongoTemplate;

    private WebTestClient client;

    /** Va en todos los nombres de la prueba: sirve para encontrarlos y para borrarlos al terminar. */
    private final String token = UUID.randomUUID().toString().substring(0, 8);

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + environment.getProperty("local.server.port"))
                .build();
    }

    @AfterEach
    void cleanUp() {
        for (String collection : List.of("products", "branches", "franchises")) {
            collection(collection).deleteMany(Filters.regex("name", token));
        }
    }

    private MongoCollection<Document> collection(String name) {
        return mongoTemplate.getCollection(name);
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

    private UUID franchise(String name) {
        return post("/franchises", Map.of("name", name + "-" + token));
    }

    private UUID branch(UUID franchiseId, String name) {
        return post("/franchises/{franchiseId}/branches", Map.of("name", name + "-" + token), franchiseId);
    }

    private UUID product(UUID branchId, String name, int stock) {
        return post("/branches/{branchId}/products", Map.of("name", name + "-" + token, "stock", stock), branchId);
    }

    /** Deja el nombre con espacios al borde, como lo guardaba un {@code PUT} antes de recortar. */
    private void dirty(String collection, String name, String dirtyName) {
        collection(collection).updateOne(Filters.eq("name", name + "-" + token), Updates.set("name", dirtyName));
    }

    /** Lo mismo para todos los documentos con ese nombre (por ejemplo, la misma sucursal en dos franquicias). */
    private void dirtyAll(String collection, String name, String dirtyName) {
        collection(collection).updateMany(Filters.eq("name", name + "-" + token), Updates.set("name", dirtyName));
    }

    private Document find(String collection, String name) {
        return collection(collection).find(Filters.eq("name", name)).first();
    }

    private void migrate() {
        new _0008__TrimNames().apply(mongoTemplate);
    }

    @Test
    void trimsTheNamesOfFranchisesBranchesAndProducts_keepingTheRestOfEachDocument() {
        UUID franchiseId = franchise("F");
        UUID branchId = branch(franchiseId, "B");
        product(branchId, "P", 7);
        franchise("Clean");
        Document cleanBefore = find("franchises", "Clean-" + token);

        Document franchiseBefore = find("franchises", "F-" + token);
        Document branchBefore = find("branches", "B-" + token);
        Document productBefore = find("products", "P-" + token);
        dirty("franchises", "F", "  F-" + token + " \t");
        dirty("branches", "B", "\n B-" + token + "  ");
        dirty("products", "P", " P-" + token + "   ");

        migrate();

        // Quedan con el nombre limpio y con todo lo demás igual (id, padre, stock, contadores)
        assertThat(find("franchises", "F-" + token)).isEqualTo(franchiseBefore);
        assertThat(find("branches", "B-" + token)).isEqualTo(branchBefore);
        assertThat(find("products", "P-" + token)).isEqualTo(productBefore);
        assertThat(find("products", "P-" + token).getInteger("stock")).isEqualTo(7);
        // Un nombre que ya estaba limpio no se toca
        assertThat(find("franchises", "Clean-" + token)).isEqualTo(cleanBefore);
    }

    @Test
    void leavesTheNamesThatWouldRepeatAnotherNameOfTheSameParent_andTrimsTheRest() {
        // Franquicias: el nombre es único en todo el sistema
        franchise("Taken");
        franchise("Other");
        franchise("Free");
        dirty("franchises", "Other", "  taken-" + token + "  ");
        dirty("franchises", "Free", "  Free-" + token + "  ");

        // Sucursales: el nombre es único dentro de la franquicia, no entre franquicias
        branch(franchise("First"), "Main");
        branch(franchise("Second"), "Main");
        dirtyAll("branches", "Main", "  Main-" + token + "  ");

        migrate();

        // Chocaba con "Taken-…" (ignorando mayúsculas y recortado): se queda como estaba
        assertThat(find("franchises", "  taken-" + token + "  ")).isNotNull();
        assertThat(find("franchises", "Taken-" + token)).isNotNull();
        // Lo que no chocaba se recorta aunque el resto no
        assertThat(find("franchises", "Free-" + token)).isNotNull();
        assertThat(find("franchises", "  Free-" + token + "  ")).isNull();
        // Mismo nombre en dos franquicias distintas: cada una se recorta sin chocar con la otra
        assertThat(collection("branches").countDocuments(Filters.eq("name", "Main-" + token))).isEqualTo(2);
        assertThat(collection("branches").countDocuments(Filters.eq("name", "  Main-" + token + "  "))).isZero();
    }

    @Test
    void trimsOnlyOneOfTwoNamesThatBecomeTheSame() {
        franchise("One");
        franchise("Two");
        dirty("franchises", "One", "  same-" + token);
        dirty("franchises", "Two", "same-" + token + "  ");

        migrate();

        // Los dos se recortarían a lo mismo: el primero por _id se queda con el nombre, el otro no cambia
        assertThat(collection("franchises").countDocuments(Filters.eq("name", "same-" + token))).isEqualTo(1);
        long withSpaces = collection("franchises").countDocuments(Filters.or(
                Filters.eq("name", "  same-" + token), Filters.eq("name", "same-" + token + "  ")));
        assertThat(withSpaces).isEqualTo(1);
    }

    @Test
    void isIdempotent() {
        franchise("Idem");
        dirty("franchises", "Idem", "  Idem-" + token + "  ");
        migrate();
        List<Document> afterFirstRun = collection("franchises").find(Filters.regex("name", token)).into(new ArrayList<>());

        migrate();

        List<Document> afterSecondRun = collection("franchises").find(Filters.regex("name", token)).into(new ArrayList<>());
        assertThat(afterSecondRun).isEqualTo(afterFirstRun);
        assertThat(afterSecondRun).extracting(document -> document.getString("name")).containsExactly("Idem-" + token);
    }
}
