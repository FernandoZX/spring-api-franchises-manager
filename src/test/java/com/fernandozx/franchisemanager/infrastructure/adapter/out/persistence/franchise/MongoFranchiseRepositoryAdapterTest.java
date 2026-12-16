package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.franchise;

import com.fernandozx.franchisemanager.domain.exception.FranchiseAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MongoFranchiseRepositoryAdapterTest {

    @Mock
    private SpringDataFranchiseRepository springDataRepository;

    private MongoFranchiseRepositoryAdapter adapter;

    private final UUID id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        adapter = new MongoFranchiseRepositoryAdapter(springDataRepository, new FranchisePersistenceMapper());
    }

    private FranchiseDocument document(String name) {
        return FranchiseDocument.builder().id(id).name(name).build();
    }

    @Test
    void create_insertsAndMapsBackToDomain() {
        Franchise franchise = Franchise.builder().id(id).name("Acme").build();
        when(springDataRepository.insert(any(FranchiseDocument.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(adapter.create(franchise))
                .assertNext(saved -> {
                    assertThat(saved.getId()).isEqualTo(id);
                    assertThat(saved.getName()).isEqualTo("Acme");
                })
                .verifyComplete();

        verify(springDataRepository, never()).save(any(FranchiseDocument.class));
    }

    @Test
    void create_translatesDuplicateKeyToAlreadyExists() {
        Franchise franchise = Franchise.builder().id(id).name("Acme").build();
        when(springDataRepository.insert(any(FranchiseDocument.class))).thenReturn(Mono.error(new DuplicateKeyException("dup")));

        StepVerifier.create(adapter.create(franchise))
                .expectError(FranchiseAlreadyExistsException.class)
                .verify();
    }

    @Test
    void save_persistsFranchise() {
        Franchise franchise = Franchise.builder().id(id).name("New").build();
        when(springDataRepository.save(any(FranchiseDocument.class))).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(adapter.save(franchise))
                .assertNext(saved -> {
                    assertThat(saved.getId()).isEqualTo(id);
                    assertThat(saved.getName()).isEqualTo("New");
                })
                .verifyComplete();

        ArgumentCaptor<FranchiseDocument> captor = ArgumentCaptor.forClass(FranchiseDocument.class);
        verify(springDataRepository).save(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(id);
        assertThat(captor.getValue().getName()).isEqualTo("New");
    }

    @Test
    void save_translatesDuplicateKeyToAlreadyExists() {
        Franchise franchise = Franchise.builder().id(id).name("Taken").build();
        when(springDataRepository.save(any(FranchiseDocument.class))).thenReturn(Mono.error(new DuplicateKeyException("dup")));

        StepVerifier.create(adapter.save(franchise))
                .expectError(FranchiseAlreadyExistsException.class)
                .verify();
    }

    @Test
    void findById_mapsDocumentToDomain() {
        when(springDataRepository.findById(id)).thenReturn(Mono.just(document("Acme")));

        StepVerifier.create(adapter.findById(id))
                .assertNext(found -> assertThat(found.getName()).isEqualTo("Acme"))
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

        StepVerifier.create(adapter.findAll().map(Franchise::getName))
                .expectNext("A", "B")
                .verifyComplete();
    }

    @Test
    void findAllPaged_requestsPageSortedByNameAndMapsDocuments() {
        when(springDataRepository.findAllBy(any(Pageable.class))).thenReturn(Flux.just(document("A"), document("B")));

        StepVerifier.create(adapter.findAll(2, 5).map(Franchise::getName))
                .expectNext("A", "B")
                .verifyComplete();

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(springDataRepository).findAllBy(captor.capture());
        Pageable pageable = captor.getValue();
        assertThat(pageable.getPageNumber()).isEqualTo(2);
        assertThat(pageable.getPageSize()).isEqualTo(5);
        assertThat(pageable.getSort()).isEqualTo(Sort.by("name"));
    }

    @Test
    void deleteById_emitsTrueWhenDocumentRemoved() {
        when(springDataRepository.removeById(id)).thenReturn(Mono.just(1L));

        StepVerifier.create(adapter.deleteById(id))
                .expectNext(true)
                .verifyComplete();
    }

    @Test
    void deleteById_emitsFalseWhenNothingRemoved() {
        when(springDataRepository.removeById(id)).thenReturn(Mono.just(0L));

        StepVerifier.create(adapter.deleteById(id))
                .expectNext(false)
                .verifyComplete();
    }
}
