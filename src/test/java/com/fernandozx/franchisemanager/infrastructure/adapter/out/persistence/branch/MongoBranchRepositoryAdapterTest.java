package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MongoBranchRepositoryAdapterTest {

    @Mock
    private SpringDataBranchRepository springDataRepository;

    private MongoBranchRepositoryAdapter adapter;

    private final UUID id = UUID.randomUUID();
    private final UUID franchiseId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        adapter = new MongoBranchRepositoryAdapter(springDataRepository, new BranchPersistenceMapper());
    }

    private BranchDocument document(String name) {
        return BranchDocument.builder().id(id).franchiseId(franchiseId).name(name).build();
    }

    private Branch branch(String name) {
        return Branch.builder().id(id).franchiseId(franchiseId).name(name).build();
    }

    @Test
    void create_insertsAndMapsBackToDomain() {
        when(springDataRepository.insert(any(BranchDocument.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(adapter.create(branch("Main")))
                .assertNext(saved -> {
                    assertThat(saved.getId()).isEqualTo(id);
                    assertThat(saved.getFranchiseId()).isEqualTo(franchiseId);
                    assertThat(saved.getName()).isEqualTo("Main");
                })
                .verifyComplete();

        verify(springDataRepository, never()).save(any(BranchDocument.class));
    }

    @Test
    void create_propagatesRepositoryError() {
        RuntimeException failure = new RuntimeException("boom");
        when(springDataRepository.insert(any(BranchDocument.class))).thenReturn(Mono.error(failure));

        StepVerifier.create(adapter.create(branch("Main")))
                .expectErrorMatches(error -> error == failure)
                .verify();
    }

    @Test
    void save_persistsBranchWithItsFranchise() {
        when(springDataRepository.save(any(BranchDocument.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(adapter.save(branch("Renamed")))
                .assertNext(saved -> assertThat(saved.getName()).isEqualTo("Renamed"))
                .verifyComplete();

        ArgumentCaptor<BranchDocument> captor = ArgumentCaptor.forClass(BranchDocument.class);
        verify(springDataRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(id);
        assertThat(captor.getValue().getFranchiseId()).isEqualTo(franchiseId);
        assertThat(captor.getValue().getName()).isEqualTo("Renamed");
    }

    @Test
    void findById_mapsDocumentToDomain() {
        when(springDataRepository.findById(id)).thenReturn(Mono.just(document("Main")));

        StepVerifier.create(adapter.findById(id))
                .assertNext(found -> {
                    assertThat(found.getName()).isEqualTo("Main");
                    assertThat(found.getFranchiseId()).isEqualTo(franchiseId);
                })
                .verifyComplete();
    }

    @Test
    void findById_completesEmptyWhenMissing() {
        when(springDataRepository.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(adapter.findById(id))
                .verifyComplete();
    }

    @Test
    void findAll_mapsEveryDocument() {
        when(springDataRepository.findAll()).thenReturn(Flux.just(document("A"), document("B")));

        StepVerifier.create(adapter.findAll().map(Branch::getName))
                .expectNext("A", "B")
                .verifyComplete();
    }

    @Test
    void findByFranchiseId_mapsEveryDocumentOfThatFranchise() {
        when(springDataRepository.findByFranchiseIdOrderByNameAsc(franchiseId)).thenReturn(Flux.just(document("A"), document("B")));

        StepVerifier.create(adapter.findByFranchiseId(franchiseId).map(Branch::getName))
                .expectNext("A", "B")
                .verifyComplete();
    }

    @Test
    void findByFranchiseIdPaged_requestsPageSortedByNameAndMapsDocuments() {
        when(springDataRepository.findByFranchiseIdOrderByNameAsc(eq(franchiseId), any(Pageable.class)))
                .thenReturn(Flux.just(document("A"), document("B")));

        StepVerifier.create(adapter.findByFranchiseId(franchiseId, 1, 10).map(Branch::getName))
                .expectNext("A", "B")
                .verifyComplete();

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(springDataRepository).findByFranchiseIdOrderByNameAsc(eq(franchiseId), captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(1);
        assertThat(pageable.getPageSize()).isEqualTo(10);
        assertThat(pageable.getSort()).isEqualTo(Sort.by("name"));
    }

    @Test
    void findByFranchiseIdPaged_completesEmptyWhenPageHasNoData() {
        when(springDataRepository.findByFranchiseIdOrderByNameAsc(eq(franchiseId), any(Pageable.class)))
                .thenReturn(Flux.empty());

        StepVerifier.create(adapter.findByFranchiseId(franchiseId, 9, 20))
                .verifyComplete();
    }

    @Test
    void existsByFranchiseId_delegatesToRepository() {
        when(springDataRepository.existsByFranchiseId(franchiseId)).thenReturn(Mono.just(true));

        StepVerifier.create(adapter.existsByFranchiseId(franchiseId))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void delete_emitsTrueWhenDocumentRemoved() {
        when(springDataRepository.removeById(id)).thenReturn(Mono.just(1L));

        StepVerifier.create(adapter.delete(id))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void delete_emitsFalseWhenNothingRemoved() {
        when(springDataRepository.removeById(id)).thenReturn(Mono.just(0L));

        StepVerifier.create(adapter.delete(id))
                .expectNext(false)
                .verifyComplete();
    }
}
