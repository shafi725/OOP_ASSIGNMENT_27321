package com.auca.exceptions;

/** A status change is not allowed from the current status. */
public class InvalidStatusTransitionException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
