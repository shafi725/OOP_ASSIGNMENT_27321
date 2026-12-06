package com.auca.exceptions;

/** A tax period or due date is impossible or inconsistent. */
public class InvalidTaxPeriodException extends ValidationException {
    private static final long serialVersionUID = 1L;

    public InvalidTaxPeriodException(String message) {
        super(message);
    }
}
