package com.auca.exceptions;

/** A payment exceeds the balance, or a refund exceeds (or lacks) a verified overpayment. */
public class OverpaymentException extends Exception {
    private static final long serialVersionUID = 1L;

    public OverpaymentException(String message) {
        super(message);
    }
}
