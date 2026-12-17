package com.fernandozx.franchisemanager.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BranchTest {

    private final UUID franchiseId = UUID.randomUUID();

    @Test
    void createsABranchWithItsFranchiseAndName() {
        UUID id = UUID.randomUUID();

        Branch branch = new Branch(id, franchiseId, "Main");

        assertThat(branch.id()).isEqualTo(id);
        assertThat(branch.franchiseId()).isEqualTo(franchiseId);
        assertThat(branch.name()).isEqualTo("Main");
    }

    @Test
    void allowsAMissingIdBecauseItIsAssignedWhenTheBranchIsCreated() {
        assertThat(new Branch(null, franchiseId, "Main").id()).isNull();
    }

    @Test
    void rejectsAMissingFranchise() {
        assertThatThrownBy(() -> new Branch(UUID.randomUUID(), null, "Main"))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("franchiseId");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void rejectsABlankName(String name) {
        assertThatThrownBy(() -> new Branch(UUID.randomUUID(), franchiseId, name))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("name");
    }

    @Test
    void builderAppliesTheSameValidation() {
        assertThatThrownBy(() -> Branch.builder().name("Main").build())
                .isInstanceOf(NullPointerException.class);
    }

    @Test
    void withIdReturnsACopyAndLeavesTheOriginalUntouched() {
        Branch original = new Branch(null, franchiseId, "Main");
        UUID id = UUID.randomUUID();

        Branch copy = original.withId(id);

        assertThat(copy).isNotSameAs(original);
        assertThat(copy.id()).isEqualTo(id);
        assertThat(copy.franchiseId()).isEqualTo(franchiseId);
        assertThat(copy.name()).isEqualTo("Main");
        assertThat(original.id()).isNull();
    }
}
