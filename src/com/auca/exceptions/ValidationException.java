package com.auca.exceptions;

/** A field or record failed a validation rule. */
public class ValidationException extends Exception {
    private static final long serialVersionUID = 1L;

    public ValidationException(String message) {
        super(message);
    }
}
