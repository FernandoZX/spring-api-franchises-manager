package com.fernandozx.franchisemanager.seed;

import com.fernandozx.franchisemanager.application.port.in.franchise.CreateFranchiseUseCase;
import com.fernandozx.franchisemanager.domain.exception.FranchiseAlreadyExistsException;
import com.fernandozx.franchisemanager.domain.model.Franchise;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.HashSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FranchiseSeederTest {

    @Mock
    private CreateFranchiseUseCase createFranchiseUseCase;

    @InjectMocks
    private FranchiseSeeder seeder;

    @Test
    void seedData_hasFifteenUniqueNames() {
        assertThat(FranchiseSeeder.FRANCHISE_NAMES).hasSize(15);
        assertThat(new HashSet<>(FranchiseSeeder.FRANCHISE_NAMES)).hasSize(15);
    }

    @Test
    void seed_createsAllFranchisesWhenDatabaseIsEmpty() {
        when(createFranchiseUseCase.createFranchise(any()))
                .thenAnswer(inv -> Mono.just(inv.getArgument(0)));

        StepVerifier.create(seeder.seed())
                .expectNext(15L)
                .verifyComplete();

        ArgumentCaptor<Franchise> captor = ArgumentCaptor.forClass(Franchise.class);
        verify(createFranchiseUseCase, times(15)).createFranchise(captor.capture());
        assertThat(captor.getAllValues())
                .extracting(Franchise::getName)
                .containsExactlyElementsOf(FranchiseSeeder.FRANCHISE_NAMES);
    }

    @Test
    void seed_isIdempotentWhenFranchisesAlreadyExist() {
        when(createFranchiseUseCase.createFranchise(any()))
                .thenReturn(Mono.error(new FranchiseAlreadyExistsException("exists")));

        StepVerifier.create(seeder.seed())
                .expectNext(0L)
                .verifyComplete();
    }

    @Test
    void seed_countsOnlyNewFranchises() {
        when(createFranchiseUseCase.createFranchise(any())).thenAnswer(inv -> {
            Franchise franchise = inv.getArgument(0);
            return franchise.getName().startsWith("P")
                    ? Mono.error(new FranchiseAlreadyExistsException("exists"))
                    : Mono.just(franchise);
        });

        long existing = FranchiseSeeder.FRANCHISE_NAMES.stream().filter(n -> n.startsWith("P")).count();

        StepVerifier.create(seeder.seed())
                .expectNext(15L - existing)
                .verifyComplete();
    }

    @Test
    void seed_propagatesUnexpectedErrors() {
        when(createFranchiseUseCase.createFranchise(any()))
                .thenReturn(Mono.error(new IllegalStateException("Mongo down")));

        StepVerifier.create(seeder.seed())
                .expectError(IllegalStateException.class)
                .verify();
    }
}
