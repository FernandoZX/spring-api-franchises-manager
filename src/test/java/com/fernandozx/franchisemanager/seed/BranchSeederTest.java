package com.fernandozx.franchisemanager.seed;

import com.fernandozx.franchisemanager.application.port.in.branch.CreateBranchUseCase;
import com.fernandozx.franchisemanager.application.port.in.branch.ListBranchUseCase;
import com.fernandozx.franchisemanager.application.port.in.franchise.ListFranchiseUseCase;
import com.fernandozx.franchisemanager.domain.model.Branch;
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
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchSeederTest {

    @Mock
    private ListFranchiseUseCase listFranchiseUseCase;
    @Mock
    private ListBranchUseCase listBranchUseCase;
    @Mock
    private CreateBranchUseCase createBranchUseCase;

    @InjectMocks
    private BranchSeeder seeder;

    private final UUID franchiseId = UUID.randomUUID();

    private Franchise franchise(String name) {
        return Franchise.builder().id(franchiseId).name(name).build();
    }

    @Test
    void seed_createsAllBranchesForAFranchiseWithoutBranches() {
        when(listFranchiseUseCase.getAllFranchises()).thenReturn(Flux.just(franchise("Burger Planet")));
        when(listBranchUseCase.getBranchesByFranchise(franchiseId)).thenReturn(Flux.empty());
        when(createBranchUseCase.createBranch(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(seeder.seed())
                .expectNext((long) SeedData.BRANCH_NAMES.size())
                .verifyComplete();

        ArgumentCaptor<Branch> captor = ArgumentCaptor.forClass(Branch.class);
        verify(createBranchUseCase, times(SeedData.BRANCH_NAMES.size())).createBranch(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(Branch::getName)
                .containsExactlyElementsOf(SeedData.BRANCH_NAMES);
        assertThat(captor.getAllValues())
                .extracting(Branch::getFranchiseId)
                .containsOnly(franchiseId);
    }

    @Test
    void seed_isIdempotentWhenBranchesAlreadyExist() {
        when(listFranchiseUseCase.getAllFranchises()).thenReturn(Flux.just(franchise("Burger Planet")));
        when(listBranchUseCase.getBranchesByFranchise(franchiseId)).thenReturn(Flux.fromIterable(
                SeedData.BRANCH_NAMES.stream()
                        .map(name -> Branch.builder().id(UUID.randomUUID()).franchiseId(franchiseId).name(name).build())
                        .toList()));

        StepVerifier.create(seeder.seed())
                .expectNext(0L)
                .verifyComplete();

        verify(createBranchUseCase, never()).createBranch(any());
    }

    @Test
    void seed_createsOnlyTheMissingBranch() {
        String existing = SeedData.BRANCH_NAMES.get(0);
        when(listFranchiseUseCase.getAllFranchises()).thenReturn(Flux.just(franchise("Burger Planet")));
        when(listBranchUseCase.getBranchesByFranchise(franchiseId)).thenReturn(Flux.just(
                Branch.builder().id(UUID.randomUUID()).franchiseId(franchiseId).name(existing).build()));
        when(createBranchUseCase.createBranch(any())).thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(seeder.seed())
                .expectNext(1L)
                .verifyComplete();

        ArgumentCaptor<Branch> captor = ArgumentCaptor.forClass(Branch.class);
        verify(createBranchUseCase).createBranch(captor.capture());
        assertThat(captor.getValue().getName()).isEqualTo(SeedData.BRANCH_NAMES.get(1));
    }

    @Test
    void seed_ignoresFranchisesThatAreNotSeedData() {
        when(listFranchiseUseCase.getAllFranchises()).thenReturn(Flux.just(franchise("Franquicia Propia")));

        StepVerifier.create(seeder.seed())
                .expectNext(0L)
                .verifyComplete();

        verify(createBranchUseCase, never()).createBranch(any());
    }

    @Test
    void seed_propagatesUnexpectedErrors() {
        when(listFranchiseUseCase.getAllFranchises()).thenReturn(Flux.just(franchise("Burger Planet")));
        when(listBranchUseCase.getBranchesByFranchise(franchiseId)).thenReturn(Flux.empty());
        when(createBranchUseCase.createBranch(any()))
                .thenReturn(Mono.error(new IllegalStateException("Mongo down")));

        StepVerifier.create(seeder.seed())
                .expectError(IllegalStateException.class)
                .verify();
    }
}
