package com.fernandozx.franchisemanager.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FranchiseTest {

    @Test
    void createsAFranchiseWithAnIdAndAName() {
        UUID id = UUID.randomUUID();

        Franchise franchise = new Franchise(id, "Acme");

        assertThat(franchise.id()).isEqualTo(id);
        assertThat(franchise.name()).isEqualTo("Acme");
    }

    @Test
    void allowsAMissingIdBecauseItIsAssignedWhenTheFranchiseIsCreated() {
        assertThat(new Franchise(null, "Acme").id()).isNull();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void rejectsABlankName(String name) {
        assertThatThrownBy(() -> new Franchise(UUID.randomUUID(), name))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("name");
    }

    @Test
    void builderAppliesTheSameValidation() {
        assertThatThrownBy(() -> Franchise.builder().id(UUID.randomUUID()).name(" ").build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void withIdReturnsACopyAndLeavesTheOriginalUntouched() {
        Franchise original = new Franchise(null, "Acme");
        UUID id = UUID.randomUUID();

        Franchise copy = original.withId(id);

        assertThat(copy).isNotSameAs(original);
        assertThat(copy.id()).isEqualTo(id);
        assertThat(copy.name()).isEqualTo("Acme");
        assertThat(original.id()).isNull();
    }

    @Test
    void twoFranchisesWithTheSameValuesAreEqual() {
        UUID id = UUID.randomUUID();

        assertThat(new Franchise(id, "Acme")).isEqualTo(new Franchise(id, "Acme"));
    }
}
