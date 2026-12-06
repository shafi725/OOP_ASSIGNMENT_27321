package com.auca.interfaces;

import com.auca.exceptions.ValidationException;

/** Anything that can check its own data and describe itself. */
public interface Validatable {
    /** Hint text used by the forms (interface constant: public static final). */
    public static final String DATE_FORMAT_HINT = "YYYY-MM-DD";

    void validate() throws ValidationException;

    void printDetails();

    String getSummary();
}
