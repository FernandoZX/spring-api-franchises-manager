package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.product;

import com.fernandozx.franchisemanager.TestcontainersConfiguration;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Product;
import com.fernandozx.franchisemanager.domain.model.TopProductRow;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Valida el adaptador de productos contra un Mongo real (Testcontainers): las migraciones crean el índice
 * único {@code {branchId, name}} (sin distinguir mayúsculas) y el validador de esquema. Cada prueba usa su
 * propia sucursal, así que no depende de lo que haya en la colección.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "app.seed.enabled=false")
class MongoProductRepositoryAdapterTest {

    @Autowired
    private ProductRepositoryPort adapter;

    @Autowired
    private ReactiveMongoTemplate mongoTemplate;

    private final UUID branchId = UUID.randomUUID();

    private Product create(UUID branchId, String name, int stock) {
        return adapter.create(Product.builder().id(UUID.randomUUID()).branchId(branchId).name(name).stock(stock).build())
                .block();
    }

    private Product create(String name, int stock) {
        return create(branchId, name, stock);
    }

    private long count() {
        return mongoTemplate.count(new Query(), ProductDocument.class).block();
    }

    private Map<UUID, TopProductRow> topByBranch(UUID... branchIds) {
        return adapter.findTopProductPerBranch(List.of(branchIds))
                .collect(Collectors.toMap(TopProductRow::branchId, Function.identity()))
                .block();
    }

    // ---------- create ----------

    @Test
    void create_persistsTheProductAndMapsItBack() {
        UUID id = UUID.randomUUID();

        StepVerifier.create(adapter.create(
                        Product.builder().id(id).branchId(branchId).name("Burger").stock(5).build()))
                .assertNext(saved -> {
                    assertThat(saved.id()).isEqualTo(id);
                    assertThat(saved.branchId()).isEqualTo(branchId);
                    assertThat(saved.name()).isEqualTo("Burger");
                    assertThat(saved.stock()).isEqualTo(5);
                })
                .verifyComplete();

        StepVerifier.create(adapter.findById(id))
                .assertNext(found -> {
                    assertThat(found.name()).isEqualTo("Burger");
                    assertThat(found.stock()).isEqualTo(5);
                })
                .verifyComplete();
    }

    @Test
    void create_neverReplacesAnExistingDocument() {
        Product original = create("Burger", 5);
        long before = count();

        StepVerifier.create(adapter.create(
                        Product.builder().id(original.id()).branchId(branchId).name("Other").stock(99).build()))
                .expectError()
                .verify();

        StepVerifier.create(adapter.findById(original.id()))
                .assertNext(found -> {
                    assertThat(found.name()).isEqualTo("Burger");
                    assertThat(found.stock()).isEqualTo(5);
                })
                .verifyComplete();
        assertThat(count()).isEqualTo(before);
    }

    @Test
    void create_translatesDuplicateKeyToAlreadyExistsInBranch() {
        create("Burger", 5);

        StepVerifier.create(adapter.create(
                        Product.builder().id(UUID.randomUUID()).branchId(branchId).name("Burger").stock(1).build()))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductAlreadyExistsException.class)
                        .hasMessageContaining("Burger")
                        .hasMessageContaining(branchId.toString()))
                .verify();
    }

    @Test
    void create_treatsNamesThatDifferOnlyInCaseAsDuplicates() {
        create("Burger", 5);

        StepVerifier.create(adapter.create(
                        Product.builder().id(UUID.randomUUID()).branchId(branchId).name("BURGER").stock(1).build()))
                .expectError(ProductAlreadyExistsException.class)
                .verify();
    }

    @Test
    void create_allowsTheSameNameInAnotherBranch() {
        create("Burger", 5);
        UUID otherBranch = UUID.randomUUID();

        StepVerifier.create(adapter.create(
                        Product.builder().id(UUID.randomUUID()).branchId(otherBranch).name("Burger").stock(1).build()))
                .assertNext(saved -> assertThat(saved.branchId()).isEqualTo(otherBranch))
                .verifyComplete();
    }

    // ---------- updateName ----------

    @Test
    void updateName_changesOnlyTheNameAndKeepsStockAndBranch() {
        Product product = create("Burger", 7);

        StepVerifier.create(adapter.updateName(product.id(), "Burger XL"))
                .assertNext(updated -> {
                    assertThat(updated.id()).isEqualTo(product.id());
                    assertThat(updated.branchId()).isEqualTo(branchId);
                    assertThat(updated.name()).isEqualTo("Burger XL");
                    assertThat(updated.stock()).isEqualTo(7);
                })
                .verifyComplete();

        StepVerifier.create(adapter.findById(product.id()))
                .assertNext(found -> {
                    assertThat(found.name()).isEqualTo("Burger XL");
                    assertThat(found.stock()).isEqualTo(7);
                })
                .verifyComplete();
    }

    @Test
    void updateName_completesEmptyAndDoesNotUpsertWhenTheProductDoesNotExist() {
        UUID missing = UUID.randomUUID();
        long before = count();

        StepVerifier.create(adapter.updateName(missing, "Ghost"))
                .verifyComplete();

        StepVerifier.create(adapter.findById(missing)).verifyComplete();
        assertThat(count()).isEqualTo(before);
    }

    @Test
    void updateName_translatesDuplicateKeyToAlreadyExists() {
        create("Burger", 5);
        Product fries = create("Fries", 3);

        StepVerifier.create(adapter.updateName(fries.id(), "Burger"))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ProductAlreadyExistsException.class)
                        .hasMessageContaining("Burger"))
                .verify();

        StepVerifier.create(adapter.updateName(fries.id(), "BURGER"))
                .expectError(ProductAlreadyExistsException.class)
                .verify();

        StepVerifier.create(adapter.findById(fries.id()))
                .assertNext(found -> assertThat(found.name()).isEqualTo("Fries"))
                .verifyComplete();
    }

    @Test
    void updateName_toANameUsedInAnotherBranchSucceeds() {
        create(UUID.randomUUID(), "Burger", 5);
        Product fries = create("Fries", 3);

        StepVerifier.create(adapter.updateName(fries.id(), "Burger"))
                .assertNext(updated -> assertThat(updated.name()).isEqualTo("Burger"))
                .verifyComplete();
    }

    @Test
    void updateName_toTheSameNameItAlreadyHasSucceeds() {
        Product product = create("Burger", 5);

        StepVerifier.create(adapter.updateName(product.id(), "Burger"))
                .assertNext(updated -> assertThat(updated.name()).isEqualTo("Burger"))
                .verifyComplete();
    }

    // ---------- updateStock ----------

    @Test
    void updateStock_changesOnlyTheStockAndKeepsName() {
        Product product = create("Burger", 5);

        StepVerifier.create(adapter.updateStock(product.id(), 20))
                .assertNext(updated -> {
                    assertThat(updated.name()).isEqualTo("Burger");
                    assertThat(updated.branchId()).isEqualTo(branchId);
                    assertThat(updated.stock()).isEqualTo(20);
                })
                .verifyComplete();

        StepVerifier.create(adapter.findById(product.id()))
                .assertNext(found -> assertThat(found.stock()).isEqualTo(20))
                .verifyComplete();
    }

    @Test
    void updateStock_acceptsZero() {
        Product product = create("Burger", 5);

        StepVerifier.create(adapter.updateStock(product.id(), 0))
                .assertNext(updated -> assertThat(updated.stock()).isZero())
                .verifyComplete();
    }

    @Test
    void updateStock_completesEmptyAndDoesNotUpsertWhenTheProductDoesNotExist() {
        UUID missing = UUID.randomUUID();
        long before = count();

        StepVerifier.create(adapter.updateStock(missing, 20))
                .verifyComplete();

        StepVerifier.create(adapter.findById(missing)).verifyComplete();
        assertThat(count()).isEqualTo(before);
    }

    // ---------- lecturas ----------

    @Test
    void findById_completesEmptyWhenMissing() {
        StepVerifier.create(adapter.findById(UUID.randomUUID()))
                .verifyComplete();
    }

    @Test
    void findByBranchIdPaged_ordersByNameAndSplitsIntoConsecutivePages() {
        // Se insertan desordenados a propósito: el orden debe venir de la consulta, no de la inserción
        for (String name : List.of("Delta", "Alfa", "Echo", "Charlie", "Bravo")) {
            create(name, 1);
        }
        create(UUID.randomUUID(), "Aaa-other-branch", 1);

        StepVerifier.create(adapter.findByBranchId(branchId, 0, 2).map(Product::name))
                .expectNext("Alfa", "Bravo")
                .verifyComplete();
        StepVerifier.create(adapter.findByBranchId(branchId, 1, 2).map(Product::name))
                .expectNext("Charlie", "Delta")
                .verifyComplete();
        StepVerifier.create(adapter.findByBranchId(branchId, 2, 2).map(Product::name))
                .expectNext("Echo")
                .verifyComplete();
    }

    @Test
    void findByBranchIdPaged_completesEmptyWhenThePageIsPastTheEnd() {
        create("Alfa", 1);

        StepVerifier.create(adapter.findByBranchId(branchId, 5, 20))
                .verifyComplete();
    }

    @Test
    void findByBranchIdPaged_pagesNeitherRepeatNorSkipProducts() {
        for (int i = 0; i < 12; i++) {
            create(String.format("Product-%02d", i), i);
        }

        StepVerifier.create(adapter.findByBranchId(branchId, 0, 5)
                        .concatWith(adapter.findByBranchId(branchId, 1, 5))
                        .concatWith(adapter.findByBranchId(branchId, 2, 5))
                        .map(Product::name).collectList())
                .assertNext(names -> assertThat(names)
                        .hasSize(12)
                        .doesNotHaveDuplicates()
                        .isSorted())
                .verifyComplete();
    }

    // ---------- findTopProductPerBranch ----------

    @Test
    void findTopProductPerBranch_returnsTheProductWithMostStockOfEachBranch() {
        UUID other = UUID.randomUUID();
        // El de más stock no es el primero por nombre ni el primero insertado
        create("Alfa", 10);
        Product zeta = create("Zeta", 20);
        create("Medio", 15);
        Product otherTop = create(other, "Solo", 3);

        Map<UUID, TopProductRow> top = topByBranch(branchId, other);

        assertThat(top).hasSize(2);
        assertThat(top.get(branchId).productId()).isEqualTo(zeta.id());
        assertThat(top.get(branchId).productName()).isEqualTo("Zeta");
        assertThat(top.get(branchId).stock()).isEqualTo(20);
        assertThat(top.get(other).productId()).isEqualTo(otherTop.id());
    }

    @Test
    void findTopProductPerBranch_breaksStockTiesByNameAscending() {
        // Tres empatados a 10, insertados sin orden alfabético; gana el primero por nombre
        create("Cherry", 10);
        Product apple = create("Apple", 10);
        create("Banana", 10);
        create("Lower stock", 9);

        Map<UUID, TopProductRow> top = topByBranch(branchId);

        assertThat(top).hasSize(1);
        assertThat(top.get(branchId).productId()).isEqualTo(apple.id());
        assertThat(top.get(branchId).productName()).isEqualTo("Apple");
        assertThat(top.get(branchId).stock()).isEqualTo(10);
    }

    @Test
    void findTopProductPerBranch_tieOnlyAppliesToTheHighestStock() {
        // "Alfa" va antes por nombre, pero no empata con el máximo
        create("Alfa", 5);
        create("Zeta", 8);
        Product yota = create("Yota", 8);

        Map<UUID, TopProductRow> top = topByBranch(branchId);

        assertThat(top.get(branchId).productId()).isEqualTo(yota.id());
        assertThat(top.get(branchId).productName()).isEqualTo("Yota");
    }

    @Test
    void findTopProductPerBranch_resolvesTiesIndependentlyInEachBranch() {
        UUID other = UUID.randomUUID();
        create("Burger", 4);
        Product fries = create("Fries", 4);
        Product otherBeta = create(other, "Beta", 7);
        create(other, "Gamma", 7);

        Map<UUID, TopProductRow> top = topByBranch(branchId, other);

        assertThat(top.get(branchId).productName()).isEqualTo("Burger");
        assertThat(top.get(branchId).productId()).isNotEqualTo(fries.id());
        assertThat(top.get(other).productId()).isEqualTo(otherBeta.id());
    }

    @Test
    void findTopProductPerBranch_whenEveryProductHasZeroStockPicksTheFirstByName() {
        create("Mango", 0);
        Product apple = create("Apple", 0);

        Map<UUID, TopProductRow> top = topByBranch(branchId);

        assertThat(top.get(branchId).productId()).isEqualTo(apple.id());
        assertThat(top.get(branchId).stock()).isZero();
    }

    @Test
    void findTopProductPerBranch_ignoresBranchesThatWereNotRequested() {
        UUID notRequested = UUID.randomUUID();
        create("Burger", 1);
        create(notRequested, "Huge", 1000);

        Map<UUID, TopProductRow> top = topByBranch(branchId);

        assertThat(top).containsOnlyKeys(branchId);
        assertThat(top.get(branchId).productName()).isEqualTo("Burger");
    }

    @Test
    void findTopProductPerBranch_omitsRequestedBranchesWithoutProducts() {
        UUID empty = UUID.randomUUID();
        create("Burger", 1);

        Map<UUID, TopProductRow> top = topByBranch(branchId, empty);

        assertThat(top).containsOnlyKeys(branchId);
    }

    @Test
    void findTopProductPerBranch_completesEmptyWhenNoBranchIsRequested() {
        create("Burger", 1);

        StepVerifier.create(adapter.findTopProductPerBranch(List.of()))
                .verifyComplete();
    }

    // ---------- borrado ----------

    @Test
    void deleteById_removesTheProductAndReturnsIt() {
        Product product = create("Burger", 5);

        StepVerifier.create(adapter.deleteById(product.id()))
                .assertNext(deleted -> {
                    assertThat(deleted.id()).isEqualTo(product.id());
                    assertThat(deleted.branchId()).isEqualTo(branchId);
                    assertThat(deleted.name()).isEqualTo("Burger");
                })
                .verifyComplete();

        StepVerifier.create(adapter.findById(product.id())).verifyComplete();
    }

    @Test
    void deleteById_completesEmptyWhenTheProductDoesNotExist() {
        StepVerifier.create(adapter.deleteById(UUID.randomUUID()))
                .verifyComplete();
    }

}
