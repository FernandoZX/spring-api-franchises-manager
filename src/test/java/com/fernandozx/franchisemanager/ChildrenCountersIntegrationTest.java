package com.fernandozx.franchisemanager;

import com.fernandozx.franchisemanager.application.service.BranchService;
import com.fernandozx.franchisemanager.application.service.FranchiseService;
import com.fernandozx.franchisemanager.application.service.ProductService;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.domain.model.Product;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Valida contra un Mongo real (Testcontainers) los contadores de hijos ({@code franchises.branchCount} y
 * {@code branches.productCount}): que sigan a las altas y bajas, que una transacción fallida los deje como
 * estaban y que el borrado condicional rechace a un padre con hijos.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "app.seed.enabled=false")
class ChildrenCountersIntegrationTest {

    private static final Duration TIMEOUT = Duration.ofSeconds(30);

    @Autowired
    private FranchiseService franchiseService;

    @Autowired
    private BranchService branchService;

    @Autowired
    private ProductService productService;

    @Autowired
    private ReactiveMongoTemplate mongoTemplate;

    private UUID newFranchise() {
        return franchiseService.createFranchise(
                Franchise.builder().name("franchise-" + UUID.randomUUID()).build()).block(TIMEOUT).id();
    }

    private UUID newBranch(UUID franchiseId, String name) {
        return branchService.createBranch(
                Branch.builder().franchiseId(franchiseId).name(name).build()).block(TIMEOUT).id();
    }

    private UUID newProduct(UUID branchId, String name) {
        return productService.createProduct(
                Product.builder().branchId(branchId).name(name).stock(1).build()).block(TIMEOUT).id();
    }

    /** Lee el contador directo de la colección, porque el modelo de dominio no lo expone. */
    private long counter(String collection, UUID id, String field) {
        Document document = mongoTemplate.findOne(
                Query.query(Criteria.where("_id").is(id)), Document.class, collection).block(TIMEOUT);
        assertThat(document).as("documento %s/%s", collection, id).isNotNull();
        return ((Number) document.get(field)).longValue();
    }

    private long branchCount(UUID franchiseId) {
        return counter("franchises", franchiseId, "branchCount");
    }

    private long productCount(UUID branchId) {
        return counter("branches", branchId, "productCount");
    }

    @Test
    void counters_followCreatesAndDeletes() {
        UUID franchiseId = newFranchise();
        assertThat(branchCount(franchiseId)).isZero();

        UUID north = newBranch(franchiseId, "North");
        UUID south = newBranch(franchiseId, "South");
        assertThat(branchCount(franchiseId)).isEqualTo(2);
        assertThat(productCount(north)).isZero();

        UUID burger = newProduct(north, "Burger");
        UUID fries = newProduct(north, "Fries");
        assertThat(productCount(north)).isEqualTo(2);
        assertThat(productCount(south)).isZero();

        StepVerifier.create(productService.deleteProduct(burger)).verifyComplete();
        assertThat(productCount(north)).isEqualTo(1);

        StepVerifier.create(productService.deleteProduct(fries)).verifyComplete();
        assertThat(productCount(north)).isZero();

        StepVerifier.create(branchService.deleteBranch(north)).verifyComplete();
        assertThat(branchCount(franchiseId)).isEqualTo(1);

        StepVerifier.create(branchService.deleteBranch(south)).verifyComplete();
        assertThat(branchCount(franchiseId)).isZero();

        StepVerifier.create(franchiseService.deleteFranchise(franchiseId)).verifyComplete();
    }

    @Test
    void createProduct_withRepeatedName_rollsBackTheCounter() {
        UUID branchId = newBranch(newFranchise(), "Main");
        newProduct(branchId, "Burger");
        assertThat(productCount(branchId)).isEqualTo(1);

        // El contador sube antes de insertar; el índice único rechaza el duplicado y la transacción lo revierte
        StepVerifier.create(productService.createProduct(
                        Product.builder().branchId(branchId).name("Burger").stock(2).build()))
                .expectError(ProductAlreadyExistsException.class)
                .verify(TIMEOUT);

        assertThat(productCount(branchId)).isEqualTo(1);
    }

    @Test
    void createBranch_inMissingFranchise_failsAndCreatesNothing() {
        UUID missingFranchise = UUID.randomUUID();

        StepVerifier.create(branchService.createBranch(
                        Branch.builder().franchiseId(missingFranchise).name("Ghost").build()))
                .expectError(FranchiseNotFoundException.class)
                .verify(TIMEOUT);

        Long branches = mongoTemplate.count(
                Query.query(Criteria.where("franchiseId").is(missingFranchise)), "branches").block(TIMEOUT);
        assertThat(branches).isZero();
    }

    @Test
    void deleteBranch_withProducts_isRejectedAndKeepsEveryCounter() {
        UUID franchiseId = newFranchise();
        UUID branchId = newBranch(franchiseId, "Main");
        newProduct(branchId, "Burger");

        StepVerifier.create(branchService.deleteBranch(branchId))
                .expectError(ResourceHasDependentsException.class)
                .verify(TIMEOUT);

        assertThat(productCount(branchId)).isEqualTo(1);
        assertThat(branchCount(franchiseId)).isEqualTo(1);
    }

    @Test
    void deleteFranchise_withBranches_isRejectedAndKeepsTheCounter() {
        UUID franchiseId = newFranchise();
        newBranch(franchiseId, "Main");

        StepVerifier.create(franchiseService.deleteFranchise(franchiseId))
                .expectError(ResourceHasDependentsException.class)
                .verify(TIMEOUT);

        assertThat(branchCount(franchiseId)).isEqualTo(1);
    }

    @Test
    void concurrentCreates_keepTheCounterExact() {
        UUID branchId = newBranch(newFranchise(), "Main");
        int products = 5;

        // Cada alta es un $inc atómico: ninguna actualización se pierde aunque lleguen a la vez
        StepVerifier.create(Flux.range(0, products)
                        .flatMap(i -> productService.createProduct(
                                Product.builder().branchId(branchId).name("Product-" + i).stock(1).build()))
                        .count())
                .expectNext((long) products)
                .verifyComplete();

        assertThat(productCount(branchId)).isEqualTo(products);
    }
}
