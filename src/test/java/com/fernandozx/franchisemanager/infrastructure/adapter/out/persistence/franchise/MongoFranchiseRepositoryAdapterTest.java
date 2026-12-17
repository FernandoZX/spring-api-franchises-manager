package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.franchise;

import com.fernandozx.franchisemanager.TestcontainersConfiguration;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.FranchiseAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import org.junit.jupiter.api.BeforeEach;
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
 * Valida el adaptador de franquicias contra un Mongo real (Testcontainers): las migraciones crean el
 * índice único de {@code name} (sin distinguir mayúsculas), el validador de esquema y el contador de hijos.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "app.seed.enabled=false")
class MongoFranchiseRepositoryAdapterTest {

    @Autowired
    private FranchiseRepositoryPort adapter;

    @Autowired
    private ReactiveMongoTemplate mongoTemplate;

    /** El contexto (y su Mongo) se comparte con otras clases: las pruebas de listado necesitan la colección vacía. */
    @BeforeEach
    void cleanFranchises() {
        mongoTemplate.remove(new Query(), FranchiseDocument.class).block();
    }

    private Franchise create(String name) {
        return adapter.create(Franchise.builder().id(UUID.randomUUID()).name(name).build()).block();
    }

    private long count() {
        return mongoTemplate.count(new Query(), FranchiseDocument.class).block();
    }

    private long branchCountOf(UUID id) {
        return mongoTemplate.findById(id, FranchiseDocument.class).block().getBranchCount();
    }

    // ---------- create ----------

    @Test
    void create_persistsTheFranchiseAndMapsItBack() {
        UUID id = UUID.randomUUID();

        StepVerifier.create(adapter.create(Franchise.builder().id(id).name("Acme").build()))
                .assertNext(saved -> {
                    assertThat(saved.id()).isEqualTo(id);
                    assertThat(saved.name()).isEqualTo("Acme");
                })
                .verifyComplete();

        StepVerifier.create(adapter.findById(id))
                .assertNext(found -> assertThat(found.name()).isEqualTo("Acme"))
                .verifyComplete();
        assertThat(branchCountOf(id)).isZero();
    }

    @Test
    void create_neverReplacesAnExistingDocument() {
        Franchise original = create("Acme");

        StepVerifier.create(adapter.create(Franchise.builder().id(original.id()).name("Other").build()))
                .expectError()
                .verify();

        StepVerifier.create(adapter.findById(original.id()))
                .assertNext(found -> assertThat(found.name()).isEqualTo("Acme"))
                .verifyComplete();
        assertThat(count()).isEqualTo(1);
    }

    @Test
    void create_translatesDuplicateKeyToAlreadyExists() {
        create("Acme");

        StepVerifier.create(adapter.create(Franchise.builder().id(UUID.randomUUID()).name("Acme").build()))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(FranchiseAlreadyExistsException.class)
                        .hasMessageContaining("Acme"))
                .verify();
        assertThat(count()).isEqualTo(1);
    }

    @Test
    void create_treatsNamesThatDifferOnlyInCaseAsDuplicates() {
        create("Acme");

        StepVerifier.create(adapter.create(Franchise.builder().id(UUID.randomUUID()).name("ACME").build()))
                .expectError(FranchiseAlreadyExistsException.class)
                .verify();
    }

    // ---------- updateName ----------

    @Test
    void updateName_changesOnlyTheNameAndKeepsTheBranchCounter() {
        Franchise franchise = create("Acme");
        adapter.incrementBranchCount(franchise.id(), 2).block();

        StepVerifier.create(adapter.updateName(franchise.id(), "Acme Corp"))
                .assertNext(updated -> {
                    assertThat(updated.id()).isEqualTo(franchise.id());
                    assertThat(updated.name()).isEqualTo("Acme Corp");
                })
                .verifyComplete();

        StepVerifier.create(adapter.findById(franchise.id()))
                .assertNext(found -> assertThat(found.name()).isEqualTo("Acme Corp"))
                .verifyComplete();
        assertThat(branchCountOf(franchise.id())).isEqualTo(2);
    }

    @Test
    void updateName_completesEmptyAndDoesNotUpsertWhenTheFranchiseDoesNotExist() {
        create("Acme");
        UUID missing = UUID.randomUUID();

        StepVerifier.create(adapter.updateName(missing, "Ghost"))
                .verifyComplete();

        StepVerifier.create(adapter.findById(missing)).verifyComplete();
        assertThat(count()).isEqualTo(1);
    }

    @Test
    void updateName_translatesDuplicateKeyToAlreadyExists() {
        create("Acme");
        Franchise other = create("Globex");

        StepVerifier.create(adapter.updateName(other.id(), "Acme"))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(FranchiseAlreadyExistsException.class)
                        .hasMessageContaining("Acme"))
                .verify();

        StepVerifier.create(adapter.updateName(other.id(), "ACME"))
                .expectError(FranchiseAlreadyExistsException.class)
                .verify();

        StepVerifier.create(adapter.findById(other.id()))
                .assertNext(found -> assertThat(found.name()).isEqualTo("Globex"))
                .verifyComplete();
    }

    @Test
    void updateName_toTheSameNameItAlreadyHasSucceeds() {
        Franchise franchise = create("Acme");

        StepVerifier.create(adapter.updateName(franchise.id(), "Acme"))
                .assertNext(updated -> assertThat(updated.name()).isEqualTo("Acme"))
                .verifyComplete();
    }

    // ---------- lecturas ----------

    @Test
    void findById_completesEmptyWhenMissing() {
        StepVerifier.create(adapter.findById(UUID.randomUUID()))
                .verifyComplete();
    }

    @Test
    void findAll_returnsEveryFranchise() {
        create("Bravo");
        create("Alfa");

        StepVerifier.create(adapter.findAll().map(Franchise::name).collectList())
                .assertNext(names -> assertThat(names).containsExactlyInAnyOrder("Alfa", "Bravo"))
                .verifyComplete();
    }

    @Test
    void findAllPaged_ordersByNameAndSplitsIntoConsecutivePages() {
        // Se insertan desordenadas a propósito: el orden debe venir de la consulta, no de la inserción
        for (String name : List.of("Delta", "Alfa", "Echo", "Charlie", "Bravo")) {
            create(name);
        }

        StepVerifier.create(adapter.findAll(0, 2).map(Franchise::name))
                .expectNext("Alfa", "Bravo")
                .verifyComplete();
        StepVerifier.create(adapter.findAll(1, 2).map(Franchise::name))
                .expectNext("Charlie", "Delta")
                .verifyComplete();
        StepVerifier.create(adapter.findAll(2, 2).map(Franchise::name))
                .expectNext("Echo")
                .verifyComplete();
    }

    @Test
    void findAllPaged_completesEmptyWhenThePageIsPastTheEnd() {
        create("Alfa");

        StepVerifier.create(adapter.findAll(5, 20))
                .verifyComplete();
    }

    @Test
    void findAllPaged_pagesNeitherRepeatNorSkipFranchises() {
        for (int i = 0; i < 12; i++) {
            create(String.format("Franchise-%02d", i));
        }

        StepVerifier.create(adapter.findAll(0, 5)
                        .concatWith(adapter.findAll(1, 5))
                        .concatWith(adapter.findAll(2, 5))
                        .map(Franchise::name).collectList())
                .assertNext(names -> assertThat(names)
                        .hasSize(12)
                        .doesNotHaveDuplicates()
                        .isSorted())
                .verifyComplete();
    }

    // ---------- borrado ----------

    // ---------- contador de sucursales ----------

    @Test
    void incrementBranchCount_addsAndSubtractsAtomically() {
        Franchise franchise = create("Acme");

        StepVerifier.create(adapter.incrementBranchCount(franchise.id(), 1))
                .assertNext(updated -> assertThat(updated.id()).isEqualTo(franchise.id()))
                .verifyComplete();
        adapter.incrementBranchCount(franchise.id(), 1).block();
        assertThat(branchCountOf(franchise.id())).isEqualTo(2);

        adapter.incrementBranchCount(franchise.id(), -1).block();
        assertThat(branchCountOf(franchise.id())).isEqualTo(1);
    }

    @Test
    void incrementBranchCount_completesEmptyAndDoesNotUpsertWhenTheFranchiseDoesNotExist() {
        UUID missing = UUID.randomUUID();

        StepVerifier.create(adapter.incrementBranchCount(missing, 1))
                .verifyComplete();

        StepVerifier.create(adapter.findById(missing)).verifyComplete();
        assertThat(count()).isZero();
    }

    @Test
    void deleteIfHasNoBranches_deletesAndReturnsTheFranchiseWhenItHasNoBranches() {
        Franchise franchise = create("Acme");

        StepVerifier.create(adapter.deleteIfHasNoBranches(franchise.id()))
                .assertNext(deleted -> {
                    assertThat(deleted.id()).isEqualTo(franchise.id());
                    assertThat(deleted.name()).isEqualTo("Acme");
                })
                .verifyComplete();

        StepVerifier.create(adapter.findById(franchise.id())).verifyComplete();
    }

    @Test
    void deleteIfHasNoBranches_keepsTheFranchiseWhileItStillHasBranches() {
        Franchise franchise = create("Acme");
        adapter.incrementBranchCount(franchise.id(), 1).block();

        StepVerifier.create(adapter.deleteIfHasNoBranches(franchise.id()))
                .verifyComplete();

        StepVerifier.create(adapter.findById(franchise.id()))
                .assertNext(found -> assertThat(found.name()).isEqualTo("Acme"))
                .verifyComplete();

        // Cuando el contador vuelve a 0 ya se puede borrar
        adapter.incrementBranchCount(franchise.id(), -1).block();
        StepVerifier.create(adapter.deleteIfHasNoBranches(franchise.id()))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    void deleteIfHasNoBranches_completesEmptyWhenTheFranchiseDoesNotExist() {
        StepVerifier.create(adapter.deleteIfHasNoBranches(UUID.randomUUID()))
                .verifyComplete();
    }

    @Test
    void deleteIfHasNoBranches_onlyRemovesTheRequestedFranchise() {
        Franchise target = create("Acme");
        Franchise other = create("Globex");

        adapter.deleteIfHasNoBranches(target.id()).block();

        StepVerifier.create(adapter.findById(other.id()))
                .expectNextCount(1)
                .verifyComplete();
    }
}
