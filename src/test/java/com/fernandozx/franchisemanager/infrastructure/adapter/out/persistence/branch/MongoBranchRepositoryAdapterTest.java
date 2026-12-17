package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.branch;

import com.fernandozx.franchisemanager.TestcontainersConfiguration;
import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.BranchAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Valida el adaptador de sucursales contra un Mongo real (Testcontainers): las migraciones crean el índice
 * único {@code {franchiseId, name}} (sin distinguir mayúsculas), el validador de esquema y el contador de hijos.
 * Cada prueba usa su propia franquicia, así que no depende de lo que haya en la colección.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "app.seed.enabled=false")
class MongoBranchRepositoryAdapterTest {

    @Autowired
    private BranchRepositoryPort adapter;

    @Autowired
    private ReactiveMongoTemplate mongoTemplate;

    private final UUID franchiseId = UUID.randomUUID();

    private Branch create(UUID franchiseId, String name) {
        return adapter.create(Branch.builder().id(UUID.randomUUID()).franchiseId(franchiseId).name(name).build()).block();
    }

    private Branch create(String name) {
        return create(franchiseId, name);
    }

    private long count() {
        return mongoTemplate.count(new Query(), BranchDocument.class).block();
    }

    private long productCountOf(UUID id) {
        return mongoTemplate.findById(id, BranchDocument.class).block().getProductCount();
    }

    // ---------- create ----------

    @Test
    void create_persistsTheBranchAndMapsItBack() {
        UUID id = UUID.randomUUID();

        StepVerifier.create(adapter.create(Branch.builder().id(id).franchiseId(franchiseId).name("Main").build()))
                .assertNext(saved -> {
                    assertThat(saved.id()).isEqualTo(id);
                    assertThat(saved.franchiseId()).isEqualTo(franchiseId);
                    assertThat(saved.name()).isEqualTo("Main");
                })
                .verifyComplete();

        StepVerifier.create(adapter.findById(id))
                .assertNext(found -> assertThat(found.name()).isEqualTo("Main"))
                .verifyComplete();
        assertThat(productCountOf(id)).isZero();
    }

    @Test
    void create_neverReplacesAnExistingDocument() {
        Branch original = create("Main");
        long before = count();

        StepVerifier.create(adapter.create(
                        Branch.builder().id(original.id()).franchiseId(franchiseId).name("Other").build()))
                .expectError()
                .verify();

        StepVerifier.create(adapter.findById(original.id()))
                .assertNext(found -> assertThat(found.name()).isEqualTo("Main"))
                .verifyComplete();
        assertThat(count()).isEqualTo(before);
    }

    @Test
    void create_translatesDuplicateKeyToAlreadyExistsInFranchise() {
        create("Main");

        StepVerifier.create(adapter.create(
                        Branch.builder().id(UUID.randomUUID()).franchiseId(franchiseId).name("Main").build()))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(BranchAlreadyExistsException.class)
                        .hasMessageContaining("Main")
                        .hasMessageContaining(franchiseId.toString()))
                .verify();
    }

    @Test
    void create_treatsNamesThatDifferOnlyInCaseAsDuplicates() {
        create("Main");

        StepVerifier.create(adapter.create(
                        Branch.builder().id(UUID.randomUUID()).franchiseId(franchiseId).name("MAIN").build()))
                .expectError(BranchAlreadyExistsException.class)
                .verify();
    }

    @Test
    void create_allowsTheSameNameInAnotherFranchise() {
        create("Main");
        UUID otherFranchise = UUID.randomUUID();

        StepVerifier.create(adapter.create(
                        Branch.builder().id(UUID.randomUUID()).franchiseId(otherFranchise).name("Main").build()))
                .assertNext(saved -> assertThat(saved.franchiseId()).isEqualTo(otherFranchise))
                .verifyComplete();
    }

    // ---------- updateName ----------

    @Test
    void updateName_changesOnlyTheNameAndKeepsFranchiseAndProductCounter() {
        Branch branch = create("Main");
        adapter.incrementProductCount(branch.id(), 3).block();

        StepVerifier.create(adapter.updateName(branch.id(), "Downtown"))
                .assertNext(updated -> {
                    assertThat(updated.id()).isEqualTo(branch.id());
                    assertThat(updated.franchiseId()).isEqualTo(franchiseId);
                    assertThat(updated.name()).isEqualTo("Downtown");
                })
                .verifyComplete();

        StepVerifier.create(adapter.findById(branch.id()))
                .assertNext(found -> {
                    assertThat(found.name()).isEqualTo("Downtown");
                    assertThat(found.franchiseId()).isEqualTo(franchiseId);
                })
                .verifyComplete();
        assertThat(productCountOf(branch.id())).isEqualTo(3);
    }

    @Test
    void updateName_completesEmptyAndDoesNotUpsertWhenTheBranchDoesNotExist() {
        UUID missing = UUID.randomUUID();
        long before = count();

        StepVerifier.create(adapter.updateName(missing, "Ghost"))
                .verifyComplete();

        StepVerifier.create(adapter.findById(missing)).verifyComplete();
        assertThat(count()).isEqualTo(before);
    }

    @Test
    void updateName_translatesDuplicateKeyToAlreadyExists() {
        create("Main");
        Branch other = create("North");

        StepVerifier.create(adapter.updateName(other.id(), "Main"))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(BranchAlreadyExistsException.class)
                        .hasMessageContaining("Main"))
                .verify();

        StepVerifier.create(adapter.updateName(other.id(), "MAIN"))
                .expectError(BranchAlreadyExistsException.class)
                .verify();

        StepVerifier.create(adapter.findById(other.id()))
                .assertNext(found -> assertThat(found.name()).isEqualTo("North"))
                .verifyComplete();
    }

    @Test
    void updateName_toANameUsedInAnotherFranchiseSucceeds() {
        create(UUID.randomUUID(), "Main");
        Branch branch = create("North");

        StepVerifier.create(adapter.updateName(branch.id(), "Main"))
                .assertNext(updated -> assertThat(updated.name()).isEqualTo("Main"))
                .verifyComplete();
    }

    @Test
    void updateName_toTheSameNameItAlreadyHasSucceeds() {
        Branch branch = create("Main");

        StepVerifier.create(adapter.updateName(branch.id(), "Main"))
                .assertNext(updated -> assertThat(updated.name()).isEqualTo("Main"))
                .verifyComplete();
    }

    // ---------- lecturas ----------

    @Test
    void findById_completesEmptyWhenMissing() {
        StepVerifier.create(adapter.findById(UUID.randomUUID()))
                .verifyComplete();
    }

    @Test
    void findByFranchiseId_returnsOnlyThatFranchiseOrderedByName() {
        for (String name : List.of("Delta", "Alfa", "Charlie", "Bravo")) {
            create(name);
        }
        create(UUID.randomUUID(), "Aaa-other-franchise");

        StepVerifier.create(adapter.findByFranchiseId(franchiseId).map(Branch::name))
                .expectNext("Alfa", "Bravo", "Charlie", "Delta")
                .verifyComplete();
    }

    @Test
    void findByFranchiseId_completesEmptyWhenTheFranchiseHasNoBranches() {
        StepVerifier.create(adapter.findByFranchiseId(UUID.randomUUID()))
                .verifyComplete();
    }

    @Test
    void findByFranchiseIdPaged_ordersByNameAndSplitsIntoConsecutivePages() {
        // Se insertan desordenadas a propósito: el orden debe venir de la consulta, no de la inserción
        for (String name : List.of("Delta", "Alfa", "Echo", "Charlie", "Bravo")) {
            create(name);
        }
        create(UUID.randomUUID(), "Aaa-other-franchise");

        StepVerifier.create(adapter.findByFranchiseId(franchiseId, 0, 2).map(Branch::name))
                .expectNext("Alfa", "Bravo")
                .verifyComplete();
        StepVerifier.create(adapter.findByFranchiseId(franchiseId, 1, 2).map(Branch::name))
                .expectNext("Charlie", "Delta")
                .verifyComplete();
        StepVerifier.create(adapter.findByFranchiseId(franchiseId, 2, 2).map(Branch::name))
                .expectNext("Echo")
                .verifyComplete();
    }

    @Test
    void findByFranchiseIdPaged_completesEmptyWhenThePageIsPastTheEnd() {
        create("Alfa");

        StepVerifier.create(adapter.findByFranchiseId(franchiseId, 5, 20))
                .verifyComplete();
    }

    @Test
    void findByFranchiseIdPaged_pagesNeitherRepeatNorSkipBranches() {
        for (int i = 0; i < 12; i++) {
            create(String.format("Branch-%02d", i));
        }

        StepVerifier.create(adapter.findByFranchiseId(franchiseId, 0, 5)
                        .concatWith(adapter.findByFranchiseId(franchiseId, 1, 5))
                        .concatWith(adapter.findByFranchiseId(franchiseId, 2, 5))
                        .map(Branch::name).collectList())
                .assertNext(names -> assertThat(names)
                        .hasSize(12)
                        .doesNotHaveDuplicates()
                        .isSorted())
                .verifyComplete();
    }

    // ---------- borrado ----------

    // ---------- contador de productos ----------

    @Test
    void incrementProductCount_addsAndSubtractsAtomically() {
        Branch branch = create("Main");

        StepVerifier.create(adapter.incrementProductCount(branch.id(), 1))
                .assertNext(updated -> assertThat(updated.id()).isEqualTo(branch.id()))
                .verifyComplete();
        adapter.incrementProductCount(branch.id(), 1).block();
        assertThat(productCountOf(branch.id())).isEqualTo(2);

        adapter.incrementProductCount(branch.id(), -1).block();
        assertThat(productCountOf(branch.id())).isEqualTo(1);
    }

    @Test
    void incrementProductCount_completesEmptyAndDoesNotUpsertWhenTheBranchDoesNotExist() {
        UUID missing = UUID.randomUUID();
        long before = count();

        StepVerifier.create(adapter.incrementProductCount(missing, 1))
                .verifyComplete();

        StepVerifier.create(adapter.findById(missing)).verifyComplete();
        assertThat(count()).isEqualTo(before);
    }

    @Test
    void deleteIfHasNoProducts_deletesAndReturnsTheBranchWhenItHasNoProducts() {
        Branch branch = create("Main");

        StepVerifier.create(adapter.deleteIfHasNoProducts(branch.id()))
                .assertNext(deleted -> {
                    assertThat(deleted.id()).isEqualTo(branch.id());
                    assertThat(deleted.franchiseId()).isEqualTo(franchiseId);
                    assertThat(deleted.name()).isEqualTo("Main");
                })
                .verifyComplete();

        StepVerifier.create(adapter.findById(branch.id())).verifyComplete();
    }

    @Test
    void deleteIfHasNoProducts_keepsTheBranchWhileItStillHasProducts() {
        Branch branch = create("Main");
        adapter.incrementProductCount(branch.id(), 1).block();

        StepVerifier.create(adapter.deleteIfHasNoProducts(branch.id()))
                .verifyComplete();

        StepVerifier.create(adapter.findById(branch.id()))
                .assertNext(found -> assertThat(found.name()).isEqualTo("Main"))
                .verifyComplete();

        // Cuando el contador vuelve a 0 ya se puede borrar
        adapter.incrementProductCount(branch.id(), -1).block();
        StepVerifier.create(adapter.deleteIfHasNoProducts(branch.id()))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void deleteIfHasNoProducts_completesEmptyWhenTheBranchDoesNotExist() {
        StepVerifier.create(adapter.deleteIfHasNoProducts(UUID.randomUUID()))
                .verifyComplete();
    }

    @Test
    void deleteIfHasNoProducts_onlyRemovesTheRequestedBranch() {
        Branch target = create("Main");
        Branch other = create("North");

        adapter.deleteIfHasNoProducts(target.id()).block();

        StepVerifier.create(adapter.findById(other.id()))
                .expectNextCount(1)
                .verifyComplete();
    }
}
