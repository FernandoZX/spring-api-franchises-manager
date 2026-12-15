package com.fernandozx.franchisemanager.application.port.out;

import com.fernandozx.franchisemanager.domain.model.Branch;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BranchRepositoryPort {
    Branch save(Branch franchise);
    Branch update(UUID id, Branch franchise);
    List<Branch> findAll();
    Optional<Branch> findById(UUID id);
    boolean delete(UUID id);
}
