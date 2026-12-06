package com.auca.taxclearance;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Validators;
import com.auca.revenueofficer.RevenueOfficer;
import java.time.LocalDate;

/** Concrete class: a tax-clearance certificate request and its decision. */
public class TaxClearance implements Identifiable, Validatable {
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    private String clearanceId;
    private RegisteredTaxpayer taxpayer;
    private LocalDate requestDate;
    private LocalDate expiryDate;
    private String status;
    private RevenueOfficer approvedBy;

    /** Constructor chaining: a new request is PENDING and has no approving officer yet. */
    public TaxClearance(String clearanceId, RegisteredTaxpayer taxpayer, LocalDate requestDate, LocalDate expiryDate) {
        this(clearanceId, taxpayer, requestDate, expiryDate, PENDING, null);
    }

    public TaxClearance(String clearanceId, RegisteredTaxpayer taxpayer, LocalDate requestDate,
                        LocalDate expiryDate, String status, RevenueOfficer approvedBy) {
        this.clearanceId = clearanceId;
        this.taxpayer = taxpayer;
        this.requestDate = requestDate;
        this.expiryDate = expiryDate;
        this.status = status;
        this.approvedBy = approvedBy;
    }

    public String getClearanceId() { return clearanceId; }
    public RegisteredTaxpayer getTaxpayer() { return taxpayer; }
    public LocalDate getRequestDate() { return requestDate; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public String getStatus() { return status; }
    public RevenueOfficer getApprovedBy() { return approvedBy; }

    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }
    public void setStatus(String status) { this.status = status; }
    public void setApprovedBy(RevenueOfficer approvedBy) { this.approvedBy = approvedBy; }

    @Override
    public String getId() {
        return clearanceId;
    }

    @Override
    public String getDisplayName() {
        return "Clearance " + clearanceId;
    }

    /** Active = approved and not yet expired. */
    @Override
    public boolean isActive() {
        return APPROVED.equals(status) && expiryDate.isAfter(LocalDate.now());
    }

    @Override
    public void validate() throws ValidationException {
        Validators.id("Clearance ID", clearanceId, 3, 30);
        if (taxpayer == null) {
            throw new ValidationException("A clearance needs a taxpayer.");
        }
        Validators.notFuture("Request date", requestDate);
        if (expiryDate == null || !expiryDate.isAfter(requestDate)) {
            throw new ValidationException("Expiry date (" + expiryDate + ") must be after the request date (" + requestDate + ").");
        }
        Validators.choice("Clearance status", status, PENDING, APPROVED, REJECTED);
        if (APPROVED.equals(status) && approvedBy == null) {
            throw new ValidationException("An approved clearance must store the approving officer.");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- TAX CLEARANCE ----");
        System.out.printf("  %-24s: %s%n", "Clearance ID", clearanceId);
        System.out.printf("  %-24s: %s%n", "Taxpayer", taxpayer.getDisplayName());
        System.out.printf("  %-24s: %s%n", "Request date", requestDate);
        System.out.printf("  %-24s: %s%n", "Expiry date", expiryDate);
        System.out.printf("  %-24s: %s%n", "Status", status);
        System.out.printf("  %-24s: %s%n", "Approved by", approvedBy == null ? "(none)" : approvedBy.getDisplayName());
    }

    @Override
    public String getSummary() {
        return "CLEARANCE | " + clearanceId + " | TIN " + taxpayer.getTin() + " | requested " + requestDate + " | expires "
                + expiryDate + " | " + status + (approvedBy == null ? "" : " by " + approvedBy.getStaffNumber());
    }
}
