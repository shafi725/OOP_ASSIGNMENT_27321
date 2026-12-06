package com.auca.exceptions;

/** A declared / assessed / penalty amount does not match the calculation rule. */
public class InvalidTaxCalculationException extends ValidationException {
    private static final long serialVersionUID = 1L;

    public InvalidTaxCalculationException(String message) {
        super(message);
    }
}
