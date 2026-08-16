package com.example.finventory.service;

import com.example.finventory.domain.TransactionStatus;

/** Signals an attempt to approve/reject a transaction that isn't PENDING_APPROVAL anymore. */
public class InvalidTransactionStateException extends RuntimeException {
    public InvalidTransactionStateException(Long transactionId, TransactionStatus currentStatus) {
        super("Transaction " + transactionId + " is " + currentStatus + ", not PENDING_APPROVAL - cannot act on it again");
    }
}
