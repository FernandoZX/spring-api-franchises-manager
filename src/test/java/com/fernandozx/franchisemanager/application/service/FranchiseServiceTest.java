package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.FranchiseAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
class FranchiseServiceTest {

    @Mock
    private FranchiseRepositoryPort repositoryPort;

    @Mock
    private BranchRepositoryPort branchRepositoryPort;

    @InjectMocks
    private FranchiseService service;

    private final UUID id = UUID.randomUUID();

    private Franchise franchise(UUID id, String name) {
        return Franchise.builder().id(id).name(name).build();
    }

    @Test
    void createFranchise_assignsUuidWhenMissing() {
        when(repositoryPort.create(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.createFranchise(franchise(null, "Acme")))
                .assertNext(saved -> {
                    assertThat(saved.getId()).isNotNull();
                    assertThat(saved.getName()).isEqualTo("Acme");
                })
                .verifyComplete();
    }

    @Test
    void createFranchise_keepsProvidedUuid() {
        when(repositoryPort.create(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.createFranchise(franchise(id, "Acme")))
                .assertNext(saved -> assertThat(saved.getId()).isEqualTo(id))
                .verifyComplete();

        ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
        verify(repositoryPort).create(captor.capture());
        assertThat(captor.getValue().getId()).isEqualTo(id);
    }

    @Test
    void getFranchise_returnsFranchiseWhenExists() {
        when(repositoryPort.findById(id)).thenReturn(Mono.just(franchise(id, "Acme")));

        StepVerifier.create(service.getFranchise(id))
                .assertNext(found -> assertThat(found.getName()).isEqualTo("Acme"))
                .verifyComplete();
    }

    @Test
    void getFranchise_failsWithNotFoundWhenMissing() {
        when(repositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.getFranchise(id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(FranchiseNotFoundException.class)
                        .hasMessageContaining(id.toString()))
                .verify();
    }

    @Test
    void getFranchises_delegatesPageAndSizeToRepository() {
        when(repositoryPort.findAll(2, 5))
                .thenReturn(Flux.just(franchise(UUID.randomUUID(), "A"), franchise(UUID.randomUUID(), "B")));

        StepVerifier.create(service.getFranchises(2, 5))
                .expectNextCount(2)
                .verifyComplete();

        verify(repositoryPort).findAll(2, 5);
        verify(repositoryPort, never()).findAll();
    }

    @Test
    void getFranchises_completesEmptyWhenPageHasNoData() {
        when(repositoryPort.findAll(9, 20)).thenReturn(Flux.empty());

        StepVerifier.create(service.getFranchises(9, 20))
                .verifyComplete();
    }

    @Test
    void getAllFranchises_emitsEveryFranchiseWithoutPaging() {
        when(repositoryPort.findAll())
                .thenReturn(Flux.just(franchise(UUID.randomUUID(), "A"), franchise(UUID.randomUUID(), "B")));

        StepVerifier.create(service.getAllFranchises())
                .expectNextCount(2)
                .verifyComplete();
    }

    @Test
    void updateFranchise_changesNameAndKeepsId() {
        when(repositoryPort.findById(id)).thenReturn(Mono.just(franchise(id, "Old")));
        when(repositoryPort.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.updateFranchise(id, franchise(UUID.randomUUID(), "New name")))
                .assertNext(updated -> {
                    assertThat(updated.getId()).isEqualTo(id);
                    assertThat(updated.getName()).isEqualTo("New name");
                })
                .verifyComplete();
    }

    @Test
    void updateFranchise_failsWithNotFoundAndDoesNotSave() {
        when(repositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.updateFranchise(id, franchise(null, "New name")))
                .expectError(FranchiseNotFoundException.class)
                .verify();

        verify(repositoryPort, never()).save(any());
    }

    @Test
    void updateFranchise_propagatesAlreadyExists() {
        when(repositoryPort.findById(id)).thenReturn(Mono.just(franchise(id, "Old")));
        when(repositoryPort.save(any()))
                .thenReturn(Mono.error(new FranchiseAlreadyExistsException("taken")));

        StepVerifier.create(service.updateFranchise(id, franchise(null, "Taken")))
                .expectError(FranchiseAlreadyExistsException.class)
                .verify();
    }

    @Test
    void deleteFranchise_completesWhenDeleted() {
        when(branchRepositoryPort.existsByFranchiseId(id)).thenReturn(Mono.just(false));
        when(repositoryPort.deleteById(id)).thenReturn(Mono.just(true));

        StepVerifier.create(service.deleteFranchise(id))
                .verifyComplete();

        verify(repositoryPort).deleteById(id);
    }

    @Test
    void deleteFranchise_failsWithConflictAndDoesNotDeleteWhenItHasBranches() {
        when(branchRepositoryPort.existsByFranchiseId(id)).thenReturn(Mono.just(true));

        StepVerifier.create(service.deleteFranchise(id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ResourceHasDependentsException.class)
                        .hasMessageContaining(id.toString())
                        .hasMessageContaining("branches"))
                .verify();

        verify(repositoryPort, never()).deleteById(any());
    }

    @Test
    void deleteFranchise_failsWithNotFoundWhenNothingDeleted() {
        when(branchRepositoryPort.existsByFranchiseId(id)).thenReturn(Mono.just(false));
        when(repositoryPort.deleteById(id)).thenReturn(Mono.just(false));

        StepVerifier.create(service.deleteFranchise(id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(FranchiseNotFoundException.class)
                        .hasMessageContaining(id.toString()))
                .verify();
    }
}
