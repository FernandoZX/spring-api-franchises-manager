package com.fernandozx.franchisemanager.domain.exception;

import java.util.UUID;

public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(UUID id) {
        super("Product " + id + " not found");
    }
    public ProductNotFoundException(String message) { super(message); }
}
