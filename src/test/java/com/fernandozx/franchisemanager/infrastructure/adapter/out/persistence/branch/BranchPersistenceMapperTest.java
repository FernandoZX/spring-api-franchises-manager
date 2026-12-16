package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BranchPersistenceMapperTest {

    private final BranchPersistenceMapper mapper = new BranchPersistenceMapper();

    @Test
    void roundTrip_keepsIdFranchiseIdAndName() {
        Branch branch = new Branch(UUID.randomUUID(), UUID.randomUUID(), "Main");

        BranchDocument document = mapper.toDocument(branch);
        Branch result = mapper.toDomain(document);

        assertThat(document.getFranchiseId()).isEqualTo(branch.getFranchiseId());
        assertThat(result.getId()).isEqualTo(branch.getId());
        assertThat(result.getFranchiseId()).isEqualTo(branch.getFranchiseId());
        assertThat(result.getName()).isEqualTo("Main");
    }

    @Test
    void lists_areMappedElementByElement() {
        UUID franchiseId = UUID.randomUUID();
        List<Branch> branches = List.of(
                new Branch(UUID.randomUUID(), franchiseId, "A"),
                new Branch(UUID.randomUUID(), franchiseId, "B"));

        assertThat(mapper.toDomains(mapper.toDocuments(branches)))
                .extracting(Branch::getName)
                .containsExactly("A", "B");
    }

    @Test
    void nullList_isMappedAsEmpty() {
        assertThat(mapper.toDocuments(null)).isEmpty();
        assertThat(mapper.toDomains(null)).isEmpty();
    }
}
