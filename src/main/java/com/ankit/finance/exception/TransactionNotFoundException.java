package com.ankit.finance.exception;

/** Thrown when no transaction exists with the requested id. Mapped to HTTP 404. */
public class TransactionNotFoundException extends RuntimeException {

    public TransactionNotFoundException(Long id) {
        super("Transaction with id " + id + " was not found");
    }
}
