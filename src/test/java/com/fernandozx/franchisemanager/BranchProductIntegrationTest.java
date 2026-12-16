package com.fernandozx.franchisemanager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.Map;
import java.util.UUID;

/**
 * Extremo a extremo contra un Mongo real (Testcontainers):
 * franquicia -> sucursal -> producto por HTTP, con migraciones aplicadas.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "app.seed.enabled=false")
class BranchProductIntegrationTest {

    private static final String API = "/api/v1";

    @Autowired
    private Environment environment;

    private WebTestClient client;

    @BeforeEach
    void setUp() {
        client = WebTestClient.bindToServer()
                .baseUrl("http://localhost:" + environment.getProperty("local.server.port"))
                .build();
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
    void nestedDelete_returns404WhenChildBelongsToAnotherParent() {
        UUID franchiseId = newFranchise();
        UUID north = post("/franchises/{franchiseId}/branches", Map.of("name", "North"), franchiseId);
        UUID south = post("/franchises/{franchiseId}/branches", Map.of("name", "South"), franchiseId);
        UUID productId = post("/branches/{branchId}/products", Map.of("name", "Burger", "stock", 1), north);

        client.delete().uri(API + "/branches/{branchId}/products/{productId}", south, productId)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.detail").value(detail -> org.assertj.core.api.Assertions.assertThat(detail.toString())
                        .contains("does not belong to"));

        client.get().uri(API + "/products/{id}", productId).exchange().expectStatus().isOk();

        client.delete().uri(API + "/branches/{branchId}/products/{productId}", north, productId)
                .exchange()
                .expectStatus().isNoContent();

        client.delete().uri(API + "/franchises/{franchiseId}/branches/{branchId}", newFranchise(), south)
                .exchange()
                .expectStatus().isNotFound();

        client.delete().uri(API + "/franchises/{franchiseId}/branches/{branchId}", franchiseId, south)
                .exchange()
                .expectStatus().isNoContent();
    }

    @Test
    void topStock_returnsAllProductsOfEachBranchFromHighestToLowestStock() {
        UUID franchiseId = newFranchise();
        UUID north = post("/franchises/{franchiseId}/branches", Map.of("name", "North"), franchiseId);
        UUID south = post("/franchises/{franchiseId}/branches", Map.of("name", "South"), franchiseId);
        post("/franchises/{franchiseId}/branches", Map.of("name", "Empty"), franchiseId);
        post("/branches/{branchId}/products", Map.of("name", "Fries", "stock", 10), north);
        post("/branches/{branchId}/products", Map.of("name", "Burger", "stock", 40), north);
        // Empate a 7 en South: se desempata por nombre
        post("/branches/{branchId}/products", Map.of("name", "Salad", "stock", 7), south);
        post("/branches/{branchId}/products", Map.of("name", "Pizza", "stock", 7), south);

        // Sucursales por nombre (Empty, North, South); productos de mayor a menor stock en cada una
        client.get().uri(API + "/franchises/{franchiseId}/products/top-stock", franchiseId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.franchises[0].id").isEqualTo(franchiseId.toString())
                .jsonPath("$.franchises[0].branches.length()").isEqualTo(3)
                .jsonPath("$.franchises[0].branches[0].name").isEqualTo("Empty")
                .jsonPath("$.franchises[0].branches[0].products.length()").isEqualTo(0)
                .jsonPath("$.franchises[0].branches[1].id").isEqualTo(north.toString())
                .jsonPath("$.franchises[0].branches[1].name").isEqualTo("North")
                .jsonPath("$.franchises[0].branches[1].products.length()").isEqualTo(2)
                .jsonPath("$.franchises[0].branches[1].products[0].name").isEqualTo("Burger")
                .jsonPath("$.franchises[0].branches[1].products[0].stock").isEqualTo(40)
                .jsonPath("$.franchises[0].branches[1].products[1].name").isEqualTo("Fries")
                .jsonPath("$.franchises[0].branches[1].products[1].stock").isEqualTo(10)
                .jsonPath("$.franchises[0].branches[2].id").isEqualTo(south.toString())
                .jsonPath("$.franchises[0].branches[2].products.length()").isEqualTo(2)
                .jsonPath("$.franchises[0].branches[2].products[0].name").isEqualTo("Pizza")
                .jsonPath("$.franchises[0].branches[2].products[1].name").isEqualTo("Salad");

        client.get().uri(API + "/franchises/{franchiseId}/products/top-stock", UUID.randomUUID())
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void maxStock_returnsProductsFromHighestToLowestStockWithoutAnId() {
        UUID franchiseId = newFranchise();
        UUID north = post("/franchises/{franchiseId}/branches", Map.of("name", "North"), franchiseId);
        post("/branches/{branchId}/products", Map.of("name", "Fries", "stock", 10), north);
        post("/branches/{branchId}/products", Map.of("name", "Burger", "stock", 40), north);

        // Otras pruebas comparten la base: se pide el máximo de página y se busca esta franquicia
        client.get().uri(API + "/franchises/products/max-stock?size=100")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.franchises[?(@.id == '" + franchiseId + "')].branches[0].name").isEqualTo("North")
                .jsonPath("$.franchises[?(@.id == '" + franchiseId + "')].branches[0].products.length()").isEqualTo(2)
                .jsonPath("$.franchises[?(@.id == '" + franchiseId + "')].branches[0].products[0].name").isEqualTo("Burger")
                .jsonPath("$.franchises[?(@.id == '" + franchiseId + "')].branches[0].products[0].stock").isEqualTo(40)
                .jsonPath("$.franchises[?(@.id == '" + franchiseId + "')].branches[0].products[1].name").isEqualTo("Fries");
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
}
