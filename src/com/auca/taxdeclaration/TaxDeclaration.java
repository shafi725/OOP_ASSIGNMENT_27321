package com.auca.taxdeclaration;

import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Validators;
import com.auca.taxobligation.TaxObligation;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Concrete class: the taxpayer's declaration of taxable amount and tax for one obligation. */
public class TaxDeclaration implements Identifiable, Validatable {
    public static final String FILED = "FILED";
    public static final String LATE = "LATE";
    public static final String REJECTED = "REJECTED";
    public static final String ASSESSED = "ASSESSED";

    private String declarationId;
    private TaxObligation obligation;
    private LocalDate filingDate;
    private BigDecimal taxableAmount;
    private BigDecimal declaredTax;
    private String status;

    public TaxDeclaration(String declarationId, TaxObligation obligation, LocalDate filingDate,
                          BigDecimal taxableAmount, BigDecimal declaredTax, String status) {
        this.declarationId = declarationId;
        this.obligation = obligation;
        this.filingDate = filingDate;
        this.taxableAmount = taxableAmount;
        this.declaredTax = declaredTax;
        this.status = status;
    }

    public String getDeclarationId() { return declarationId; }
    public TaxObligation getObligation() { return obligation; }
    public LocalDate getFilingDate() { return filingDate; }
    public BigDecimal getTaxableAmount() { return taxableAmount; }
    public BigDecimal getDeclaredTax() { return declaredTax; }
    public String getStatus() { return status; }

    public void setTaxableAmount(BigDecimal taxableAmount) { this.taxableAmount = taxableAmount; }
    public void setDeclaredTax(BigDecimal declaredTax) { this.declaredTax = declaredTax; }
    public void setStatus(String status) { this.status = status; }

    /** Additional business operation (documented here): was it filed after the obligation's due date? */
    public boolean isFiledLate() {
        return filingDate.isAfter(obligation.getDueDate());
    }

    @Override
    public String getId() {
        return declarationId;
    }

    @Override
    public String getDisplayName() {
        return declarationId + " for " + obligation.getObligationId();
    }

    @Override
    public boolean isActive() {
        return !REJECTED.equals(status);
    }

    @Override
    public void validate() throws ValidationException {
        Validators.id("Declaration ID", declarationId, 3, 30);
        if (obligation == null) {
            throw new ValidationException("A declaration needs an obligation.");
        }
        Validators.notFuture("Filing date", filingDate);
        if (filingDate.isBefore(obligation.getPeriodStart())) {
            throw new ValidationException("Filing date (" + filingDate + ") cannot precede the period start (" + obligation.getPeriodStart() + ").");
        }
        Validators.checkMoney("Taxable amount", taxableAmount, false);
        Validators.checkMoney("Declared tax", declaredTax, false);
        Validators.choice("Declaration status", status, FILED, LATE, REJECTED, ASSESSED);
        BigDecimal expected = obligation.getTaxType().calculateTax(taxableAmount);
        if (declaredTax.subtract(expected).abs().compareTo(Validators.TOLERANCE) > 0) {
            throw new InvalidTaxCalculationException("Declared tax " + declaredTax.toPlainString() + " does not match the expected tax "
                    + expected.toPlainString() + " (taxable amount x rate / 100).");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- TAX DECLARATION ----");
        System.out.printf("  %-24s: %s%n", "Declaration ID", declarationId);
        System.out.printf("  %-24s: %s%n", "Obligation", obligation.getDisplayName());
        System.out.printf("  %-24s: %s%n", "Taxpayer", obligation.getTaxpayer().getDisplayName());
        System.out.printf("  %-24s: %s%n", "Filing date", filingDate);
        System.out.printf("  %-24s: %s%n", "Taxable amount", taxableAmount.toPlainString());
        System.out.printf("  %-24s: %s%n", "Declared tax", declaredTax.toPlainString());
        System.out.printf("  %-24s: %s%n", "Status", status);
    }

    @Override
    public String getSummary() {
        return "DECLARATION | " + declarationId + " | " + obligation.getObligationId() + " | filed " + filingDate
                + " | taxable " + taxableAmount.toPlainString() + " | tax " + declaredTax.toPlainString() + " | " + status;
    }
}
