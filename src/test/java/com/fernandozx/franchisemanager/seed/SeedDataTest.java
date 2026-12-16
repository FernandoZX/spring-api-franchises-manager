package com.fernandozx.franchisemanager.seed;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class SeedDataTest {

    @Test
    void everySeededFranchiseHasAProductCatalog() {
        assertThat(SeedData.PRODUCTS_BY_FRANCHISE.keySet())
                .containsExactlyInAnyOrderElementsOf(FranchiseSeeder.FRANCHISE_NAMES);
    }

    @Test
    void eachCatalogHasThreeUniqueProducts() {
        SeedData.PRODUCTS_BY_FRANCHISE.forEach((franchise, products) -> {
            assertThat(products).as(franchise).hasSize(3);
            assertThat(new HashSet<>(products)).as(franchise).hasSize(3);
        });
    }

    @Test
    void branchNamesAreUnique() {
        assertThat(new HashSet<>(SeedData.BRANCH_NAMES)).hasSameSizeAs(SeedData.BRANCH_NAMES);
    }

    @Test
    void stockIsWithinRangeForEveryFranchiseBranchAndProduct() {
        for (int f = 0; f < FranchiseSeeder.FRANCHISE_NAMES.size(); f++) {
            for (int b = 0; b < SeedData.BRANCH_NAMES.size(); b++) {
                for (int p = 0; p < 3; p++) {
                    assertThat(SeedData.stockFor(f, b, p)).isBetween(10, 99);
                }
            }
        }
    }

    @Test
    void stocksAreDistinctWithinABranchSoThereIsASingleTopProduct() {
        for (int f = 0; f < FranchiseSeeder.FRANCHISE_NAMES.size(); f++) {
            for (int b = 0; b < SeedData.BRANCH_NAMES.size(); b++) {
                final int franchise = f;
                final int branch = b;
                List<Integer> stocks = IntStream.range(0, 3)
                        .mapToObj(p -> SeedData.stockFor(franchise, branch, p))
                        .toList();
                assertThat(new HashSet<>(stocks)).as("franchise %d branch %d", f, b).hasSize(3);
            }
        }
    }
}
