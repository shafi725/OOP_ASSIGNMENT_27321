package com.auca.main;

import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.ValidationException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;

/** Reusable validation / parsing rules (text, dates, money, status transitions). */
public final class Validators {
    public static final BigDecimal MAX_MONEY = new BigDecimal("999999999999.99");
    public static final BigDecimal TOLERANCE = new BigDecimal("0.01");
    public static final BigDecimal HUNDRED = new BigDecimal("100");

    private static final LocalDate MIN_DATE = LocalDate.of(1900, 1, 1);
    private static final Pattern EMAIL = Pattern.compile("^[A-Za-z0-9._%+\\-]+@([A-Za-z0-9\\-]+\\.)+[A-Za-z]{2,}$");
    private static final Pattern PHONE = Pattern.compile("^\\+?\\d{10,15}$");
    private static final Pattern PERSON = Pattern.compile("^[\\p{L}][\\p{L} .'\\-]*$");
    private static final Pattern IDENT = Pattern.compile("^[A-Za-z0-9_\\-]+$");
    private static final Pattern COMPANY = Pattern.compile("^[A-Z0-9\\-]{5,30}$");
    private static final Pattern ISO_DATE = Pattern.compile("^\\d{4}-\\d{2}-\\d{2}$");
    private static final Pattern DECIMAL = Pattern.compile("^-?\\d+(\\.\\d+)?$");

    private Validators() {
    }

    private static String required(String label, String v) throws ValidationException {
        if (v == null || v.trim().isEmpty()) {
            throw new ValidationException(label + " is required (blank values are not accepted).");
        }
        return v.trim();
    }

    /** Trimmed text with a length range. */
    public static String text(String label, String v, int min, int max) throws ValidationException {
        String t = required(label, v);
        if (t.length() < min || t.length() > max) {
            throw new ValidationException(label + " must be " + min + "-" + max + " characters (got " + t.length() + ").");
        }
        return t;
    }

    /** Person name: 2-60 characters, letters, spaces, apostrophe, hyphen, dot. */
    public static String personName(String label, String v) throws ValidationException {
        String t = text(label, v, 2, 60);
        if (!PERSON.matcher(t).matches()) {
            throw new ValidationException(label + " may contain only letters, spaces, apostrophes, hyphens and dots.");
        }
        return t;
    }

    /** Identifier / code: letters, digits, '-' and '_' only; stored in UPPER CASE. */
    public static String id(String label, String v, int min, int max) throws ValidationException {
        String t = text(label, v, min, max);
        if (!IDENT.matcher(t).matches()) {
            throw new ValidationException(label + " may contain only letters, digits, '-' and '_' (no spaces).");
        }
        return t.toUpperCase();
    }

    public static String email(String v) throws ValidationException {
        String t = required("Email", v);
        if (t.length() > 120) {
            throw new ValidationException("Email must be at most 120 characters (got " + t.length() + ").");
        }
        if (t.contains("..") || !EMAIL.matcher(t).matches()) {
            throw new ValidationException("Email '" + t + "' is not a valid address (expected name@domain.tld).");
        }
        return t;
    }

    public static String phone(String v) throws ValidationException {
        String t = required("Phone number", v);
        if (!PHONE.matcher(t).matches()) {
            throw new ValidationException("Phone number must be 10-15 digits with an optional leading + (no spaces).");
        }
        return t;
    }

    public static String digits(String label, String v, int exact) throws ValidationException {
        String t = required(label, v);
        if (!t.matches("\\d+")) {
            throw new ValidationException(label + " must contain digits only.");
        }
        if (t.length() != exact) {
            throw new ValidationException(label + " must be exactly " + exact + " digits (got " + t.length() + ").");
        }
        return t;
    }

    public static String companyNo(String v) throws ValidationException {
        String t = required("Company registration number", v);
        if (!COMPANY.matcher(t).matches()) {
            throw new ValidationException("Company registration number must be 5-30 UPPERCASE letters, digits or hyphens.");
        }
        return t;
    }

    /** Case-insensitive choice from a fixed list; returns the upper-case value. */
    public static String choice(String label, String v, String... allowed) throws ValidationException {
        String t = required(label, v).toUpperCase();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < allowed.length; i++) {
            if (allowed[i].equals(t)) {
                return t;
            }
            sb.append(i == 0 ? "" : ", ").append(allowed[i]);
        }
        throw new ValidationException(label + " must be one of: " + sb + " (got '" + t + "').");
    }

    public static boolean yesNo(String label, String v) throws ValidationException {
        String t = required(label, v).toUpperCase();
        if (t.equals("YES") || t.equals("Y")) {
            return true;
        }
        if (t.equals("NO") || t.equals("N")) {
            return false;
        }
        throw new ValidationException(label + " must be YES or NO.");
    }

    /** Strict YYYY-MM-DD; impossible dates (2026-02-30, 2026-13-01) are rejected. */
    public static LocalDate parseDate(String label, String v) throws ValidationException {
        String t = required(label, v);
        if (!ISO_DATE.matcher(t).matches()) {
            throw new ValidationException(label + " must use the format YYYY-MM-DD (got '" + t + "').");
        }
        try {
            return LocalDate.parse(t);
        } catch (DateTimeParseException e) {
            throw new ValidationException(label + " '" + t + "' is not a real calendar date.");
        }
    }

    /** A date that must exist and must not be in the future. */
    public static LocalDate notFuture(String label, LocalDate d) throws ValidationException {
        if (d == null) {
            throw new ValidationException(label + " is required.");
        }
        if (d.isAfter(LocalDate.now())) {
            throw new ValidationException(label + " (" + d + ") cannot be in the future.");
        }
        return d;
    }

    /** A date of birth: not null, not in the future, not before 1900. */
    public static LocalDate birthDate(String label, LocalDate d) throws ValidationException {
        notFuture(label, d);
        if (d.isBefore(MIN_DATE)) {
            throw new ValidationException(label + " cannot be before 1900-01-01.");
        }
        return d;
    }

    public static void before(String earlierLabel, LocalDate earlier, String laterLabel, LocalDate later)
            throws ValidationException {
        if (earlier == null || later == null || !earlier.isBefore(later)) {
            throw new ValidationException(earlierLabel + " (" + earlier + ") must precede " + laterLabel + " (" + later + ").");
        }
    }

    /** Money value: at most 2 decimals, within range, sign rule applied. */
    public static BigDecimal checkMoney(String label, BigDecimal v, boolean allowNegative) throws ValidationException {
        if (v == null) {
            throw new ValidationException(label + " is required.");
        }
        if (v.scale() > 2) {
            throw new ValidationException(label + " allows at most 2 decimal places.");
        }
        if (!allowNegative && v.signum() < 0) {
            throw new ValidationException(label + " cannot be negative.");
        }
        if (v.abs().compareTo(MAX_MONEY) > 0) {
            throw new ValidationException(label + " exceeds the maximum of 999999999999.99.");
        }
        return v.setScale(2);
    }

    public static BigDecimal parseMoney(String label, String v, boolean allowNegative) throws ValidationException {
        String t = required(label, v);
        if (!DECIMAL.matcher(t).matches()) {
            throw new ValidationException(label + " must be a plain decimal number such as 1250.50 (got '" + t + "').");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(t);
        } catch (NumberFormatException e) {
            throw new ValidationException(label + " is not a valid number.");
        }
        return checkMoney(label, value, allowNegative);
    }

    /** Percentage 0..100 inclusive with at most 2 decimals. */
    public static BigDecimal checkRate(String label, BigDecimal v) throws ValidationException {
        if (v == null) {
            throw new ValidationException(label + " is required.");
        }
        if (v.scale() > 2) {
            throw new ValidationException(label + " allows at most 2 decimal places.");
        }
        if (v.signum() < 0 || v.compareTo(HUNDRED) > 0) {
            throw new ValidationException(label + " must be between 0 and 100 inclusive.");
        }
        return v.setScale(2);
    }

    public static BigDecimal parseRate(String label, String v) throws ValidationException {
        String t = required(label, v);
        if (!DECIMAL.matcher(t).matches()) {
            throw new ValidationException(label + " must be a plain number between 0 and 100 (got '" + t + "').");
        }
        try {
            return checkRate(label, new BigDecimal(t));
        } catch (NumberFormatException e) {
            throw new ValidationException(label + " is not a valid number.");
        }
    }

    /** Allowed status changes per entity. Same -> same is always accepted. */
    public static void checkTransition(String entity, String from, String to) throws InvalidStatusTransitionException {
        if (from.equals(to)) {
            return;
        }
        String allowed;
        switch (entity) {
            case "TAXPAYER":
                allowed = from.equals("ACTIVE") ? "INACTIVE,SUSPENDED" : from.equals("INACTIVE") ? "ACTIVE" : "ACTIVE,INACTIVE";
                break;
            case "DECLARATION":
                allowed = (from.equals("FILED") || from.equals("LATE")) ? "ASSESSED,REJECTED" : "";
                break;
            case "ASSESSMENT":
                allowed = from.equals("DRAFT") ? "CONFIRMED,CANCELLED" : from.equals("CONFIRMED") ? "CANCELLED" : "";
                break;
            case "REFUND":
            case "CLEARANCE":
                allowed = from.equals("PENDING") ? "APPROVED,REJECTED" : "";
                break;
            default:
                allowed = "";
        }
        if (!("," + allowed + ",").contains("," + to + ",")) {
            throw new InvalidStatusTransitionException(entity.toLowerCase() + " status cannot change from " + from + " to " + to
                    + (allowed.isEmpty() ? " (" + from + " is a final status)." : " (allowed: " + allowed.replace(",", ", ") + ")."));
        }
    }
}
