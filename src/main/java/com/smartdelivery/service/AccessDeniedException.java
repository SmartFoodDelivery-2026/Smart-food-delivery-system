package com.smartdelivery.service;

/**
 * Thrown when a user tries to use an operation that their role does not allow,
 * or to read data that belongs to another user.
 */
public class AccessDeniedException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public AccessDeniedException(String message) {
        super(message);
    }
}
