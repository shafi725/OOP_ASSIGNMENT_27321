package com.auca.exceptions;

/** A unique value (ID, TIN, reference...) is already used by another record. */
public class DuplicateRecordException extends Exception {
    private static final long serialVersionUID = 1L;

    public DuplicateRecordException(String message) {
        super(message);
    }
}
