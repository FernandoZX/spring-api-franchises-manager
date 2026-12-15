package com.fernandozx.franchisemanager.domain.exception;

import java.util.UUID;

public class BranchNotFoundException extends RuntimeException {
    public BranchNotFoundException(String message) {
        super(message);
    }
    public BranchNotFoundException(UUID id) {
        super(String.format("Branch with id %s not found", id));
    }
}
