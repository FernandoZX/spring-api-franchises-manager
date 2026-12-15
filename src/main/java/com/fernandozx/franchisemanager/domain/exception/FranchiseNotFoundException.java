package com.fernandozx.franchisemanager.domain.exception;

import java.util.UUID;

public class FranchiseNotFoundException extends RuntimeException {
    public FranchiseNotFoundException(String message) {
        super(message);
    }
    public FranchiseNotFoundException(UUID id) {
        super("Franchise: " + id + " not found");
    }
}
