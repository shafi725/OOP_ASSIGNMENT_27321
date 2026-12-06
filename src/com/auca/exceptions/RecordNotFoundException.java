package com.auca.exceptions;

/** A record requested by ID / TIN does not exist. */
public class RecordNotFoundException extends Exception {
    private static final long serialVersionUID = 1L;

    public RecordNotFoundException(String message) {
        super(message);
    }
}
