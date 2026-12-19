package com.smartdelivery.service;

/**
 * Thrown when system data cannot be read from or written to disk.
 */
public class StorageException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
