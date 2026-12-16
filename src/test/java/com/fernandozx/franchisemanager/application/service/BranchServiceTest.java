package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.FranchiseRepositoryPort;
import com.fernandozx.franchisemanager.application.port.out.ProductRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.FranchiseNotFoundException;
import com.fernandozx.franchisemanager.domain.exception.ResourceHasDependentsException;
import com.fernandozx.franchisemanager.domain.exception.ResourceNotAssociatedException;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchServiceTest {

    @Mock
    private BranchRepositoryPort branchRepositoryPort;

    @Mock
    private FranchiseRepositoryPort franchiseRepositoryPort;

    @Mock
    private ProductRepositoryPort productRepositoryPort;

    private BranchService service;

    private final UUID id = UUID.randomUUID();
    private final UUID franchiseId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        service = new BranchService(branchRepositoryPort, franchiseRepositoryPort, productRepositoryPort);
    }

    private Branch branch(UUID id, UUID franchiseId, String name) {
        return Branch.builder().id(id).franchiseId(franchiseId).name(name).build();
    }

    private void franchiseExists() {
        when(franchiseRepositoryPort.findById(franchiseId))
                .thenReturn(Mono.just(Franchise.builder().id(franchiseId).name("Acme").build()));
    }

    @Test
    void createBranch_assignsIdAndCreatesWhenFranchiseExists() {
        franchiseExists();
        when(branchRepositoryPort.create(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(service.createBranch(branch(null, franchiseId, "Main")))
                .assertNext(saved -> {
                    assertThat(saved.getId()).isNotNull();
                    assertThat(saved.getFranchiseId()).isEqualTo(franchiseId);
                })
                .verifyComplete();
    }

    @Test
    void createBranch_failsWithFranchiseNotFoundAndDoesNotCreate() {
        when(franchiseRepositoryPort.findById(franchiseId)).thenReturn(Mono.empty());

        StepVerifier.create(service.createBranch(branch(null, franchiseId, "Main")))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(FranchiseNotFoundException.class)
                        .hasMessageContaining(franchiseId.toString()))
                .verify();

        verify(branchRepositoryPort, never()).create(any());
    }

    @Test
    void getBranchesByFranchise_emitsBranchesOfExistingFranchise() {
        franchiseExists();
        when(branchRepositoryPort.findByFranchiseId(franchiseId))
                .thenReturn(Flux.just(branch(UUID.randomUUID(), franchiseId, "A"), branch(UUID.randomUUID(), franchiseId, "B")));

        StepVerifier.create(service.getBranchesByFranchise(franchiseId).map(Branch::getName))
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

        StepVerifier.create(service.getBranchesByFranchise(franchiseId, 2, 5).map(Branch::getName))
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
    void updateBranch_changesNameAndKeepsIdAndFranchise() {
        when(branchRepositoryPort.findById(id)).thenReturn(Mono.just(branch(id, franchiseId, "Old")));
        when(branchRepositoryPort.save(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        // El franchiseId de la petición se ignora: una sucursal no cambia de franquicia al renombrarla
        StepVerifier.create(service.updateBranch(id, branch(null, UUID.randomUUID(), "New")))
                .assertNext(updated -> {
                    assertThat(updated.getId()).isEqualTo(id);
                    assertThat(updated.getFranchiseId()).isEqualTo(franchiseId);
                    assertThat(updated.getName()).isEqualTo("New");
                })
                .verifyComplete();
    }

    @Test
    void updateBranch_failsWithNotFoundAndDoesNotSave() {
        when(branchRepositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.updateBranch(id, branch(null, franchiseId, "New")))
                .expectError(BranchNotFoundException.class)
                .verify();

        verify(branchRepositoryPort, never()).save(any());
    }

    @Test
    void deleteBranch_completesWhenDeleted() {
        when(productRepositoryPort.existsByBranchId(id)).thenReturn(Mono.just(false));
        when(branchRepositoryPort.delete(id)).thenReturn(Mono.just(true));

        StepVerifier.create(service.deleteBranch(id))
                .verifyComplete();
    }

    @Test
    void deleteBranch_failsWithConflictAndDoesNotDeleteWhenItHasProducts() {
        when(productRepositoryPort.existsByBranchId(id)).thenReturn(Mono.just(true));

        StepVerifier.create(service.deleteBranch(id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ResourceHasDependentsException.class)
                        .hasMessageContaining("products"))
                .verify();

        verify(branchRepositoryPort, never()).delete(any());
    }

    @Test
    void deleteBranch_failsWithNotFoundWhenNothingDeleted() {
        when(productRepositoryPort.existsByBranchId(id)).thenReturn(Mono.just(false));
        when(branchRepositoryPort.delete(id)).thenReturn(Mono.just(false));

        StepVerifier.create(service.deleteBranch(id))
                .expectError(BranchNotFoundException.class)
                .verify();
    }

    @Test
    void deleteBranchFromFranchise_deletesWhenBranchBelongsToFranchise() {
        when(branchRepositoryPort.findById(id)).thenReturn(Mono.just(branch(id, franchiseId, "Main")));
        when(productRepositoryPort.existsByBranchId(id)).thenReturn(Mono.just(false));
        when(branchRepositoryPort.delete(id)).thenReturn(Mono.just(true));

        StepVerifier.create(service.deleteBranchFromFranchise(franchiseId, id))
                .verifyComplete();
    }

    @Test
    void deleteBranchFromFranchise_failsWithNotAssociatedWhenBranchBelongsToAnotherFranchise() {
        UUID otherFranchise = UUID.randomUUID();
        when(branchRepositoryPort.findById(id)).thenReturn(Mono.just(branch(id, otherFranchise, "Main")));

        StepVerifier.create(service.deleteBranchFromFranchise(franchiseId, id))
                .expectErrorSatisfies(error -> assertThat(error)
                        .isInstanceOf(ResourceNotAssociatedException.class)
                        .hasMessageContaining(id.toString())
                        .hasMessageContaining(franchiseId.toString()))
                .verify();

        verify(branchRepositoryPort, never()).delete(any());
    }

    @Test
    void deleteBranchFromFranchise_failsWithNotFoundWhenBranchMissing() {
        when(branchRepositoryPort.findById(id)).thenReturn(Mono.empty());

        StepVerifier.create(service.deleteBranchFromFranchise(franchiseId, id))
                .expectError(BranchNotFoundException.class)
                .verify();
    }
}
