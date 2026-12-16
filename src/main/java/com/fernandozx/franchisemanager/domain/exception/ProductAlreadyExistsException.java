package com.fernandozx.franchisemanager.domain.exception;

public class ProductAlreadyExistsException extends RuntimeException{
    public  ProductAlreadyExistsException(String message) {
        super(message);
    }
}
