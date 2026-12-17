package com.fernandozx.franchisemanager.domain.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductTest {

    private final UUID branchId = UUID.randomUUID();

    @Test
    void createsAProductWithItsBranchNameAndStock() {
        UUID id = UUID.randomUUID();

        Product product = new Product(id, branchId, "Burger", 5);

        assertThat(product.id()).isEqualTo(id);
        assertThat(product.branchId()).isEqualTo(branchId);
        assertThat(product.name()).isEqualTo("Burger");
        assertThat(product.stock()).isEqualTo(5);
    }

    @Test
    void allowsAMissingIdBecauseItIsAssignedWhenTheProductIsCreated() {
        assertThat(new Product(null, branchId, "Burger", 5).id()).isNull();
    }

    @Test
    void acceptsZeroStock() {
        assertThat(new Product(UUID.randomUUID(), branchId, "Burger", 0).stock()).isZero();
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, -100, Integer.MIN_VALUE})
    void rejectsNegativeStock(int stock) {
        assertThatThrownBy(() -> new Product(UUID.randomUUID(), branchId, "Burger", stock))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("stock");
    }

    @Test
    void rejectsAMissingBranch() {
        assertThatThrownBy(() -> new Product(UUID.randomUUID(), null, "Burger", 5))
                .isInstanceOf(NullPointerException.class)
                .hasMessageContaining("branchId");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n"})
    void rejectsABlankName(String name) {
        assertThatThrownBy(() -> new Product(UUID.randomUUID(), branchId, name, 5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("name");
    }

    @Test
    void builderAppliesTheSameValidation() {
        assertThatThrownBy(() -> Product.builder().branchId(branchId).name("Burger").stock(-1).build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void withIdReturnsACopyAndLeavesTheOriginalUntouched() {
        Product original = new Product(null, branchId, "Burger", 5);
        UUID id = UUID.randomUUID();

        Product copy = original.withId(id);

        assertThat(copy).isNotSameAs(original);
        assertThat(copy.id()).isEqualTo(id);
        assertThat(copy.branchId()).isEqualTo(branchId);
        assertThat(copy.name()).isEqualTo("Burger");
        assertThat(copy.stock()).isEqualTo(5);
        assertThat(original.id()).isNull();
    }
}
