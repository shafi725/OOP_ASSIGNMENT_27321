package com.auca.exceptions;

/** A required related record is missing (it can be registered first). */
public class PrerequisiteMissingException extends Exception {
    private static final long serialVersionUID = 1L;

    public PrerequisiteMissingException(String message) {
        super(message);
    }
}
