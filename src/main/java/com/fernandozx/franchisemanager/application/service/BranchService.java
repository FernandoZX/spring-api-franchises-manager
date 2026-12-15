package com.fernandozx.franchisemanager.application.service;

import com.fernandozx.franchisemanager.application.port.in.branch.*;
import com.fernandozx.franchisemanager.application.port.out.BranchRepositoryPort;
import com.fernandozx.franchisemanager.domain.exception.BranchNotFoundException;
import com.fernandozx.franchisemanager.domain.model.Branch;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.UUID;

@RequiredArgsConstructor
public class BranchService implements CreateBranchUseCase, UpdateBranchUseCase, DeleteBranchUseCase, GetBranchUseCase, ListBranchUseCase {

    private final BranchRepositoryPort  branchRepositoryPort;

    @Override
    public Branch createBranch(Branch branch) {
        return branchRepositoryPort.save(branch);
    }

    @Override
    public boolean deleteBranch(UUID id) {
        return branchRepositoryPort.delete(id);
    }

    @Override
    public Branch getBranch(UUID id) {
        return branchRepositoryPort.findById(id).orElseThrow(() -> new BranchNotFoundException(id));
    }

    @Override
    public List<Branch> getBranches() {
        return branchRepositoryPort.findAll();
    }

    @Override
    public Branch updateBranch(UUID branchId, Branch branch) {
        return updateBranch(branchId, branch);
    }
}
