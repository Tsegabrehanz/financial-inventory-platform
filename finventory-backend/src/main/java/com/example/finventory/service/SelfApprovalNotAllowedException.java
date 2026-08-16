package com.example.finventory.service;

/** Signals that a user attempted to approve/reject a transaction they themselves created. */
public class SelfApprovalNotAllowedException extends RuntimeException {
    public SelfApprovalNotAllowedException() {
        super("You cannot approve or reject a transaction you created yourself (segregation of duties)");
    }
}
