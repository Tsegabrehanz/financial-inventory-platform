package com.example.finventory.service;

/** Signals that a transaction id passed to {@code TransactionService} does not exist. */
public class TransactionNotFoundException extends RuntimeException {
    public TransactionNotFoundException(Long transactionId) {
        super("No transaction found with id " + transactionId);
    }
}
