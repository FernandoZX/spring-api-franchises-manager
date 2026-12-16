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
        Branch branch = Branch.builder().id(UUID.randomUUID()).franchiseId(UUID.randomUUID()).name("Main").build();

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
                Branch.builder().id(UUID.randomUUID()).franchiseId(franchiseId).name("A").build(),
                Branch.builder().id(UUID.randomUUID()).franchiseId(franchiseId).name("B").build());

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
