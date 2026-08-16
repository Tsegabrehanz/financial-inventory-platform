package com.example.finventory.service;

/** Signals that a change-password request's "current password" didn't match. */
public class InvalidCurrentPasswordException extends RuntimeException {
    public InvalidCurrentPasswordException() {
        super("Current password is incorrect");
    }
}
