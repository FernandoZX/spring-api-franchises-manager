package com.fernandozx.franchisemanager.application.port.in.branch;

import java.util.UUID;

public interface DeleteBranchUseCase {
    boolean deleteBranch(UUID id);
}
