package com.example.finventory.service;

import com.example.finventory.domain.TransactionStatus;

/** Signals an attempt to void a transaction that isn't currently APPROVED. */
public class VoidNotAllowedException extends RuntimeException {
    public VoidNotAllowedException(Long transactionId, TransactionStatus currentStatus) {
        super("Transaction " + transactionId + " is " + currentStatus + " - only an APPROVED transaction can be voided");
    }
}
