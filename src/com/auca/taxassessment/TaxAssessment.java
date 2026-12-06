package com.auca.taxassessment;

import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Validators;
import com.auca.taxdeclaration.TaxDeclaration;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Concrete class: the authority's assessment of one declaration. */
public class TaxAssessment implements Identifiable, Validatable {
    public static final String DRAFT = "DRAFT";
    public static final String CONFIRMED = "CONFIRMED";
    public static final String CANCELLED = "CANCELLED";

    private String assessmentId;
    private TaxDeclaration declaration;
    private BigDecimal assessedTax;
    private BigDecimal adjustmentAmount;
    private LocalDate assessmentDate;
    private String status;

    /** Constructor chaining: a new assessment always starts as DRAFT. */
    public TaxAssessment(String assessmentId, TaxDeclaration declaration, BigDecimal assessedTax,
                         BigDecimal adjustmentAmount, LocalDate assessmentDate) {
        this(assessmentId, declaration, assessedTax, adjustmentAmount, assessmentDate, DRAFT);
    }

    public TaxAssessment(String assessmentId, TaxDeclaration declaration, BigDecimal assessedTax,
                         BigDecimal adjustmentAmount, LocalDate assessmentDate, String status) {
        this.assessmentId = assessmentId;
        this.declaration = declaration;
        this.assessedTax = assessedTax;
        this.adjustmentAmount = adjustmentAmount;
        this.assessmentDate = assessmentDate;
        this.status = status;
    }

    public String getAssessmentId() { return assessmentId; }
    public TaxDeclaration getDeclaration() { return declaration; }
    public BigDecimal getAssessedTax() { return assessedTax; }
    public BigDecimal getAdjustmentAmount() { return adjustmentAmount; }
    public LocalDate getAssessmentDate() { return assessmentDate; }
    public String getStatus() { return status; }

    public void setAssessedTax(BigDecimal assessedTax) { this.assessedTax = assessedTax; }
    public void setAdjustmentAmount(BigDecimal adjustmentAmount) { this.adjustmentAmount = adjustmentAmount; }
    public void setAssessmentDate(LocalDate assessmentDate) { this.assessmentDate = assessmentDate; }
    public void setStatus(String status) { this.status = status; }

    /** Additional business operation (documented here): assessment total = assessedTax + adjustmentAmount. */
    public BigDecimal getTotalAssessed() {
        return assessedTax.add(adjustmentAmount);
    }

    @Override
    public String getId() {
        return assessmentId;
    }

    @Override
    public String getDisplayName() {
        return assessmentId + " for " + declaration.getDeclarationId();
    }

    @Override
    public boolean isActive() {
        return !CANCELLED.equals(status);
    }

    @Override
    public void validate() throws ValidationException {
        Validators.id("Assessment ID", assessmentId, 3, 30);
        if (declaration == null) {
            throw new ValidationException("An assessment needs a declaration.");
        }
        Validators.checkMoney("Assessed tax", assessedTax, false);
        Validators.checkMoney("Adjustment amount", adjustmentAmount, true);
        Validators.notFuture("Assessment date", assessmentDate);
        if (assessmentDate.isBefore(declaration.getFilingDate())) {
            throw new ValidationException("Assessment date (" + assessmentDate + ") cannot precede the filing date (" + declaration.getFilingDate() + ").");
        }
        Validators.choice("Assessment status", status, DRAFT, CONFIRMED, CANCELLED);
        BigDecimal expected = declaration.getObligation().getTaxType().calculateTax(declaration.getTaxableAmount());
        if (assessedTax.subtract(expected).abs().compareTo(Validators.TOLERANCE) > 0) {
            throw new InvalidTaxCalculationException("Assessed tax " + assessedTax.toPlainString() + " does not match the expected tax "
                    + expected.toPlainString() + " for the declaration.");
        }
        if (getTotalAssessed().signum() < 0) {
            throw new InvalidTaxCalculationException("Assessment total (" + getTotalAssessed().toPlainString() + ") cannot be negative.");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- TAX ASSESSMENT ----");
        System.out.printf("  %-24s: %s%n", "Assessment ID", assessmentId);
        System.out.printf("  %-24s: %s%n", "Declaration", declaration.getDisplayName());
        System.out.printf("  %-24s: %s%n", "Taxpayer", declaration.getObligation().getTaxpayer().getDisplayName());
        System.out.printf("  %-24s: %s%n", "Assessed tax", assessedTax.toPlainString());
        System.out.printf("  %-24s: %s%n", "Adjustment amount", adjustmentAmount.toPlainString());
        System.out.printf("  %-24s: %s%n", "Total assessed", getTotalAssessed().toPlainString());
        System.out.printf("  %-24s: %s%n", "Assessment date", assessmentDate);
        System.out.printf("  %-24s: %s%n", "Status", status);
    }

    @Override
    public String getSummary() {
        return "ASSESSMENT | " + assessmentId + " | " + declaration.getDeclarationId() + " | total " + getTotalAssessed().toPlainString()
                + " | " + assessmentDate + " | " + status;
    }
}
