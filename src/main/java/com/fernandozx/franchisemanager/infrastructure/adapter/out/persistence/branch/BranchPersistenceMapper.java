package com.fernandozx.franchisemanager.infrastructure.adapter.out.persistence.branch;

import com.fernandozx.franchisemanager.domain.model.Branch;
import com.fernandozx.franchisemanager.infrastructure.adapter.out.mapper.PersistenceMapper;
import org.springframework.stereotype.Component;

@Component
public class BranchPersistenceMapper implements PersistenceMapper<Branch, BranchDocument> {

    @Override
    public BranchDocument toDocument(Branch branch) {
        return BranchDocument.builder()
                .id(branch.getId())
                .franchiseId(branch.getFranchiseId())
                .name(branch.getName())
                .build();
    }

    @Override
    public Branch toDomain(BranchDocument document) {
        return new Branch(
                document.getId(),
                document.getFranchiseId(),
                document.getName()
        );
    }
}
