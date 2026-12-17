package com.fernandozx.franchisemanager.application.service;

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
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FranchiseServiceTest {

    @Mock
    private FranchiseRepositoryPort repositoryPort;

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
                    assertThat(saved.id()).isNotNull();
                    assertThat(saved.name()).isEqualTo("Acme");
                })
                .verifyComplete();
    }

    @Test
    void createFranchise_doesNotMutateTheReceivedFranchise() {
        when(repositoryPort.create(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        Franchise received = franchise(null, "Acme");

        StepVerifier.create(service.createFranchise(received))
                .assertNext(saved -> assertThat(saved.id()).isNotNull())
                .verifyComplete();

        assertThat(received.id()).isNull();
    }

    @Test
    void createFranchise_keepsProvidedUuid() {
        when(repositoryPort.create(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.createFranchise(franchise(id, "Acme")))
                .assertNext(saved -> assertThat(saved.id()).isEqualTo(id))
                .verifyComplete();

        ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
        verify(repositoryPort).create(captor.capture());
        assertThat(captor.getValue().id()).isEqualTo(id);
    }

    @Test
    void getFranchise_returnsFranchiseWhenExists() {
        when(repositoryPort.findById(id)).thenReturn(Mono.just(franchise(id, "Acme")));

        StepVerifier.create(service.getFranchise(id))
                .assertNext(found -> assertThat(found.name()).isEqualTo("Acme"))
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
    void updateName_delegatesToRepositoryAndReturnsUpdatedFranchise() {
        when(repositoryPort.updateName(id, "New name")).thenReturn(Mono.just(franchise(id, "New name")));

        StepVerifier.create(service.updateName(id, "New name"))
                .assertNext(updated -> {
                    assertThat(updated.id()).isEqualTo(id);
                    assertThat(updated.name()).isEqualTo("New name");
                })
                .verifyComplete();

        // Una sola llamada al puerto: ni findById ni save
        verify(repositoryPort).updateName(id, "New name");
        verifyNoMoreInteractions(repositoryPort);
    }

    @Test
    void updateName_failsWithNotFoundWhenRepositoryEmitsNothing() {
        when(repositoryPort.updateName(id, "New name")).thenReturn(Mono.empty());

        StepVerifier.create(service.updateName(id, "New name"))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(FranchiseNotFoundException.class)
                        .hasMessageContaining(id.toString()))
                .verify();

        verify(repositoryPort).updateName(id, "New name");
        verifyNoMoreInteractions(repositoryPort);
    }

    @Test
    void updateName_propagatesAlreadyExists() {
        when(repositoryPort.updateName(id, "Taken"))
                .thenReturn(Mono.error(new FranchiseAlreadyExistsException("taken")));

        StepVerifier.create(service.updateName(id, "Taken"))
                .expectError(FranchiseAlreadyExistsException.class)
                .verify();
    }

    @Test
    void deleteFranchise_completesWhenDeletedWithoutBranches() {
        when(repositoryPort.deleteIfHasNoBranches(id)).thenReturn(Mono.just(franchise(id, "Acme")));

        StepVerifier.create(service.deleteFranchise(id))
                .verifyComplete();

        // Una sola operación atómica: no hay que consultar antes si tiene sucursales
        verify(repositoryPort).deleteIfHasNoBranches(id);
        verify(repositoryPort, never()).findById(any());
    }

    @Test
    void deleteFranchise_failsWithConflictWhenItHasBranches() {
        // El borrado condicional no borra nada, pero la franquicia existe
        when(repositoryPort.deleteIfHasNoBranches(id)).thenReturn(Mono.empty());
        when(repositoryPort.findById(id)).thenReturn(Mono.just(franchise(id, "Acme")));

        StepVerifier.create(service.deleteFranchise(id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ResourceHasDependentsException.class)
                        .hasMessageContaining(id.toString())
                        .hasMessageContaining("branches"))
                .verify();
    }

    @Test
    void deleteFranchise_failsWithNotFoundWhenFranchiseDoesNotExist() {
        when(repositoryPort.deleteIfHasNoBranches(id)).thenReturn(Mono.empty());
        when(repositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.deleteFranchise(id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(FranchiseNotFoundException.class)
                        .hasMessageContaining(id.toString()))
                .verify();
    }
}
