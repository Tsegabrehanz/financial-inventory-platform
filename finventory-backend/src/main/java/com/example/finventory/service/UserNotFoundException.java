package com.example.finventory.service;

/** Signals that a user id passed to {@code UserManagementService} does not exist. */
public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(Long userId) {
        super("No user found with id " + userId);
    }
}
