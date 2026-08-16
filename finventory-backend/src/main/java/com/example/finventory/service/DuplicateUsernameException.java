package com.example.finventory.service;

/** Signals an attempt to create a user with a username that already exists. */
public class DuplicateUsernameException extends RuntimeException {
    public DuplicateUsernameException(String username) {
        super("Username '" + username + "' is already taken");
    }
}
