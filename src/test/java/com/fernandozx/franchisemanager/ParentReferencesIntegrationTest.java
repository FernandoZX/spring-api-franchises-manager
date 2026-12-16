package com.fernandozx.franchisemanager;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.ProductAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import com.fernandozx.franchisemanager.domain.model.Product;
import org.bson.Document;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Valida contra un Mongo real (Testcontainers) la migración _0004: referencias al padre,
 * validadores de esquema e índice único de productos por sucursal.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "app.seed.enabled=false")
class ParentReferencesIntegrationTest {

    @Autowired
    private FranchiseRepositoryPort franchiseRepositoryPort;

    @Autowired
    private BranchRepositoryPort branchRepositoryPort;

    @Autowired
    private ProductRepositoryPort productRepositoryPort;

    @Autowired
    private ReactiveMongoTemplate mongoTemplate;

    private Franchise newFranchise() {
        return franchiseRepositoryPort.create(
                Franchise.builder().id(UUID.randomUUID()).name("franchise-" + UUID.randomUUID()).build()).block();
    }

    private Branch newBranch(UUID franchiseId, String name) {
        return branchRepositoryPort.create(
                Branch.builder().id(UUID.randomUUID()).franchiseId(franchiseId).name(name).build()).block();
    }

    private Mono<Product> createProduct(UUID branchId, String name) {
        return productRepositoryPort.create(new Product(UUID.randomUUID(), branchId, name, 3));
    }

    @Test
    void productName_isUniqueWithinBranch() {
        Branch branch = newBranch(newFranchise().getId(), "Main");
        createProduct(branch.getId(), "Burger").block();

        StepVerifier.create(createProduct(branch.getId(), "Burger"))
                .expectError(ProductAlreadyExistsException.class)
                .verify();
    }

    @Test
    void productName_canRepeatAcrossBranches() {
        UUID franchiseId = newFranchise().getId();
        Branch north = newBranch(franchiseId, "North");
        Branch south = newBranch(franchiseId, "South");
        createProduct(north.getId(), "Burger").block();

        StepVerifier.create(createProduct(south.getId(), "Burger"))
                .assertNext(saved -> assertThat(saved.getBranchId()).isEqualTo(south.getId()))
                .verifyComplete();
    }

    @Test
    void renamingProduct_toNameTakenInSameBranch_fails() {
        Branch branch = newBranch(newFranchise().getId(), "Main");
        createProduct(branch.getId(), "Burger").block();
        Product fries = createProduct(branch.getId(), "Fries").block();

        StepVerifier.create(productRepositoryPort.save(new Product(fries.getId(), branch.getId(), "Burger", 1)))
                .expectError(ProductAlreadyExistsException.class)
                .verify();
    }

    @Test
    void findByParent_returnsOnlyChildrenOfThatParent() {
        UUID franchiseA = newFranchise().getId();
        UUID franchiseB = newFranchise().getId();
        Branch a1 = newBranch(franchiseA, "A1");
        newBranch(franchiseA, "A2");
        newBranch(franchiseB, "B1");
        createProduct(a1.getId(), "Burger").block();
        createProduct(a1.getId(), "Fries").block();

        StepVerifier.create(branchRepositoryPort.findByFranchiseId(franchiseA).map(Branch::getName).sort())
                .expectNext("A1", "A2")
                .verifyComplete();

        StepVerifier.create(productRepositoryPort.findByBranchId(a1.getId()).map(Product::getName).sort())
                .expectNext("Burger", "Fries")
                .verifyComplete();
    }

    @Test
    void schemaValidator_rejectsBranchWithoutFranchiseId() {
        Document orphan = new Document("_id", UUID.randomUUID()).append("name", "Orphan");

        StepVerifier.create(mongoTemplate.getCollection("branches")
                        .flatMap(collection -> Mono.from(collection.insertOne(orphan))))
                .expectErrorSatisfies(error -> assertThat(error.getMessage()).contains("Document failed validation"))
                .verify();
    }

    @Test
    void schemaValidator_rejectsProductWithoutBranchId() {
        Document orphan = new Document("_id", UUID.randomUUID()).append("name", "Orphan").append("stock", 1);

        StepVerifier.create(mongoTemplate.getCollection("products")
                        .flatMap(collection -> Mono.from(collection.insertOne(orphan))))
                .expectErrorSatisfies(error -> assertThat(error.getMessage()).contains("Document failed validation"))
                .verify();
    }
}
