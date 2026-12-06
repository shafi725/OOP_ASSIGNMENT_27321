package com.auca.taxobligation;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.InvalidTaxPeriodException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Validators;
import com.auca.taxtype.TaxType;
import java.time.LocalDate;

/** Concrete class: the duty of one taxpayer to file/pay one tax type for one period. */
public class TaxObligation implements Identifiable, Validatable {
    private String obligationId;
    private RegisteredTaxpayer taxpayer;
    private TaxType taxType;
    private LocalDate periodStart;
    private LocalDate periodEnd;
    private LocalDate dueDate;

    public TaxObligation(String obligationId, RegisteredTaxpayer taxpayer, TaxType taxType,
                         LocalDate periodStart, LocalDate periodEnd, LocalDate dueDate) {
        this.obligationId = obligationId;
        this.taxpayer = taxpayer;
        this.taxType = taxType;
        this.periodStart = periodStart;
        this.periodEnd = periodEnd;
        this.dueDate = dueDate;
    }

    public String getObligationId() { return obligationId; }
    public RegisteredTaxpayer getTaxpayer() { return taxpayer; }
    public TaxType getTaxType() { return taxType; }
    public LocalDate getPeriodStart() { return periodStart; }
    public LocalDate getPeriodEnd() { return periodEnd; }
    public LocalDate getDueDate() { return dueDate; }

    public void setPeriodStart(LocalDate periodStart) { this.periodStart = periodStart; }
    public void setPeriodEnd(LocalDate periodEnd) { this.periodEnd = periodEnd; }
    public void setDueDate(LocalDate dueDate) { this.dueDate = dueDate; }

    /** Additional business operation (documented here): is the due date already behind us? */
    public boolean isOverdue(LocalDate today) {
        return dueDate.isBefore(today);
    }

    /** Additional business operation (documented here): do two periods share at least one day? */
    public static boolean periodsOverlap(LocalDate s1, LocalDate e1, LocalDate s2, LocalDate e2) {
        return !s1.isAfter(e2) && !s2.isAfter(e1);
    }

    @Override
    public String getId() {
        return obligationId;
    }

    @Override
    public String getDisplayName() {
        return obligationId + " (" + taxType.getTaxCode() + " " + periodStart + ".." + periodEnd + ")";
    }

    @Override
    public boolean isActive() {
        return taxpayer.isActive() && taxType.isActive();
    }

    @Override
    public void validate() throws ValidationException {
        Validators.id("Obligation ID", obligationId, 3, 30);
        if (taxpayer == null) {
            throw new ValidationException("An obligation needs a registered taxpayer.");
        }
        if (taxType == null) {
            throw new ValidationException("An obligation needs a tax type.");
        }
        if (periodStart == null || periodEnd == null || dueDate == null) {
            throw new InvalidTaxPeriodException("Period start, period end and due date are all required.");
        }
        if (periodStart.isAfter(periodEnd)) {
            throw new InvalidTaxPeriodException("Period start (" + periodStart + ") must be on or before period end (" + periodEnd + ").");
        }
        if (dueDate.isBefore(periodEnd)) {
            throw new InvalidTaxPeriodException("Due date (" + dueDate + ") must not precede the period end (" + periodEnd + ").");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- TAX OBLIGATION ----");
        System.out.printf("  %-24s: %s%n", "Obligation ID", obligationId);
        System.out.printf("  %-24s: %s%n", "Taxpayer", taxpayer.getDisplayName());
        System.out.printf("  %-24s: %s%n", "Tax type", taxType.getDisplayName());
        System.out.printf("  %-24s: %s%n", "Period start", periodStart);
        System.out.printf("  %-24s: %s%n", "Period end", periodEnd);
        System.out.printf("  %-24s: %s%n", "Due date", dueDate);
    }

    @Override
    public String getSummary() {
        return "OBLIGATION | " + obligationId + " | TIN " + taxpayer.getTin() + " | " + taxType.getTaxCode() + " | "
                + periodStart + ".." + periodEnd + " | due " + dueDate;
    }
}
