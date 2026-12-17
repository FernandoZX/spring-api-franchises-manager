package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.BranchAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchServiceTest {

    @Mock
    private BranchRepositoryPort branchRepositoryPort;

    @Mock
    private FranchiseRepositoryPort franchiseRepositoryPort;

    private final DirectTransactionRunner transactionRunner = new DirectTransactionRunner();

    private BranchService service;

    private final UUID id = UUID.randomUUID();
    private final UUID franchiseId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new BranchService(branchRepositoryPort, franchiseRepositoryPort, transactionRunner);
    }

    private Branch branch(UUID id, UUID franchiseId, String name) {
        return Branch.builder().id(id).franchiseId(franchiseId).name(name).build();
    }

    private Franchise franchise() {
        return Franchise.builder().id(franchiseId).name("Acme").build();
    }

    private void franchiseExists() {
        when(franchiseRepositoryPort.findById(franchiseId))
                .thenReturn(Mono.just(Franchise.builder().id(franchiseId).name("Acme").build()));
    }

    @Test
    void createBranch_assignsIdIncrementsCounterAndCreatesInOneTransaction() {
        when(franchiseRepositoryPort.incrementBranchCount(franchiseId, 1)).thenReturn(Mono.just(franchise()));
        when(branchRepositoryPort.create(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.createBranch(branch(null, franchiseId, "Main")))
                .assertNext(saved -> {
                    assertThat(saved.id()).isNotNull();
                    assertThat(saved.franchiseId()).isEqualTo(franchiseId);
                    assertThat(saved.name()).isEqualTo("Main");
                })
                .verifyComplete();

        verify(franchiseRepositoryPort).incrementBranchCount(franchiseId, 1);
        verify(branchRepositoryPort).create(any());
        assertThat(transactionRunner.calls()).isEqualTo(1);
    }

    @Test
    void createBranch_doesNotMutateTheReceivedBranch() {
        when(franchiseRepositoryPort.incrementBranchCount(franchiseId, 1)).thenReturn(Mono.just(franchise()));
        when(branchRepositoryPort.create(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));
        Branch received = branch(null, franchiseId, "Main");

        StepVerifier.create(service.createBranch(received))
                .assertNext(saved -> assertThat(saved.id()).isNotNull())
                .verifyComplete();

        assertThat(received.id()).isNull();
    }

    @Test
    void createBranch_failsWithFranchiseNotFoundAndDoesNotCreate() {
        when(franchiseRepositoryPort.incrementBranchCount(franchiseId, 1)).thenReturn(Mono.empty());

        StepVerifier.create(service.createBranch(branch(null, franchiseId, "Main")))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(FranchiseNotFoundException.class)
                        .hasMessageContaining(franchiseId.toString()))
                .verify();

        verify(branchRepositoryPort, never()).create(any());
    }

    @Test
    void createBranch_propagatesAlreadyExistsInFranchise() {
        when(franchiseRepositoryPort.incrementBranchCount(franchiseId, 1)).thenReturn(Mono.just(franchise()));
        when(branchRepositoryPort.create(any()))
                .thenReturn(Mono.error(new BranchAlreadyExistsException("taken")));

        StepVerifier.create(service.createBranch(branch(null, franchiseId, "Main")))
                .expectError(BranchAlreadyExistsException.class)
                .verify();
    }

    @Test
    void getBranchesByFranchise_emitsBranchesOfExistingFranchise() {
        franchiseExists();
        when(branchRepositoryPort.findByFranchiseId(franchiseId))
                .thenReturn(Flux.just(branch(UUID.randomUUID(), franchiseId, "A"), branch(UUID.randomUUID(), franchiseId, "B")));

        StepVerifier.create(service.getBranchesByFranchise(franchiseId).map(Branch::name))
                .expectNext("A", "B")
                .verifyComplete();
    }

    @Test
    void getBranchesByFranchise_completesEmptyWhenFranchiseHasNoBranches() {
        franchiseExists();
        when(branchRepositoryPort.findByFranchiseId(franchiseId)).thenReturn(Flux.empty());

        StepVerifier.create(service.getBranchesByFranchise(franchiseId))
                .verifyComplete();
    }

    @Test
    void getBranchesByFranchise_failsWhenFranchiseDoesNotExist() {
        when(franchiseRepositoryPort.findById(franchiseId)).thenReturn(Mono.empty());

        StepVerifier.create(service.getBranchesByFranchise(franchiseId))
                .expectError(FranchiseNotFoundException.class)
                .verify();

        verify(branchRepositoryPort, never()).findByFranchiseId(any());
    }

    @Test
    void getBranchesByFranchisePaged_delegatesPageAndSizeToRepository() {
        franchiseExists();
        when(branchRepositoryPort.findByFranchiseId(franchiseId, 2, 5))
                .thenReturn(Flux.just(branch(UUID.randomUUID(), franchiseId, "A"), branch(UUID.randomUUID(), franchiseId, "B")));

        StepVerifier.create(service.getBranchesByFranchise(franchiseId, 2, 5).map(Branch::name))
                .expectNext("A", "B")
                .verifyComplete();

        verify(branchRepositoryPort).findByFranchiseId(franchiseId, 2, 5);
        verify(branchRepositoryPort, never()).findByFranchiseId(franchiseId);
    }

    @Test
    void getBranchesByFranchisePaged_completesEmptyWhenPageHasNoData() {
        franchiseExists();
        when(branchRepositoryPort.findByFranchiseId(franchiseId, 9, 20)).thenReturn(Flux.empty());

        StepVerifier.create(service.getBranchesByFranchise(franchiseId, 9, 20))
                .verifyComplete();
    }

    @Test
    void getBranchesByFranchisePaged_failsWhenFranchiseDoesNotExist() {
        when(franchiseRepositoryPort.findById(franchiseId)).thenReturn(Mono.empty());

        StepVerifier.create(service.getBranchesByFranchise(franchiseId, 0, 20))
                .expectError(FranchiseNotFoundException.class)
                .verify();

        verify(branchRepositoryPort, never()).findByFranchiseId(any(), anyInt(), anyInt());
    }

    @Test
    void getBranch_failsWithNotFoundWhenMissing() {
        when(branchRepositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.getBranch(id))
                .expectError(BranchNotFoundException.class)
                .verify();
    }

    @Test
    void updateName_delegatesToRepositoryAndReturnsUpdatedBranch() {
        when(branchRepositoryPort.updateName(id, "New")).thenReturn(Mono.just(branch(id, franchiseId, "New")));

        StepVerifier.create(service.updateName(id, "New"))
                .assertNext(updated -> {
                    assertThat(updated.id()).isEqualTo(id);
                    assertThat(updated.franchiseId()).isEqualTo(franchiseId);
                    assertThat(updated.name()).isEqualTo("New");
                })
                .verifyComplete();

        // Una sola llamada al puerto: ni findById ni save
        verify(branchRepositoryPort).updateName(id, "New");
        verifyNoMoreInteractions(branchRepositoryPort);
    }

    @Test
    void updateName_propagatesAlreadyExists() {
        when(branchRepositoryPort.updateName(id, "Taken"))
                .thenReturn(Mono.error(new BranchAlreadyExistsException("taken")));

        StepVerifier.create(service.updateName(id, "Taken"))
                .expectError(BranchAlreadyExistsException.class)
                .verify();
    }

    @Test
    void updateName_failsWithNotFoundWhenRepositoryEmitsNothing() {
        when(branchRepositoryPort.updateName(id, "New")).thenReturn(Mono.empty());

        StepVerifier.create(service.updateName(id, "New"))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(BranchNotFoundException.class)
                        .hasMessageContaining(id.toString()))
                .verify();

        verify(branchRepositoryPort).updateName(id, "New");
        verifyNoMoreInteractions(branchRepositoryPort);
    }

    @Test
    void deleteBranch_deletesDecrementsCounterInOneTransaction() {
        when(branchRepositoryPort.deleteIfHasNoProducts(id)).thenReturn(Mono.just(branch(id, franchiseId, "Main")));
        when(franchiseRepositoryPort.incrementBranchCount(franchiseId, -1)).thenReturn(Mono.just(franchise()));

        StepVerifier.create(service.deleteBranch(id))
                .verifyComplete();

        verify(franchiseRepositoryPort).incrementBranchCount(franchiseId, -1);
        verify(branchRepositoryPort, never()).findById(any());
        assertThat(transactionRunner.calls()).isEqualTo(1);
    }

    @Test
    void deleteBranch_failsWithConflictAndDoesNotTouchCounterWhenItHasProducts() {
        // El borrado condicional no encuentra una sucursal sin productos, pero la sucursal sí existe
        when(branchRepositoryPort.deleteIfHasNoProducts(id)).thenReturn(Mono.empty());
        when(branchRepositoryPort.findById(id)).thenReturn(Mono.just(branch(id, franchiseId, "Main")));

        StepVerifier.create(service.deleteBranch(id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ResourceHasDependentsException.class)
                        .hasMessageContaining("products"))
                .verify();

        verify(franchiseRepositoryPort, never()).incrementBranchCount(any(), anyInt());
    }

    @Test
    void deleteBranch_failsWithNotFoundWhenBranchDoesNotExist() {
        when(branchRepositoryPort.deleteIfHasNoProducts(id)).thenReturn(Mono.empty());
        when(branchRepositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.deleteBranch(id))
                .expectError(BranchNotFoundException.class)
                .verify();

        verify(franchiseRepositoryPort, never()).incrementBranchCount(any(), anyInt());
    }

}
