package com.auca.exceptions;

/** An officer is not allowed to approve (inactive or approval limit too low). */
public class UnauthorizedApprovalException extends Exception {
    private static final long serialVersionUID = 1L;

    public UnauthorizedApprovalException(String message) {
        super(message);
    }
}
