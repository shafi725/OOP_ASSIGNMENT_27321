package com.auca.taxtype;

import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Validators;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Concrete class: a (fictional) tax with a percentage rate and a filing frequency. */
public class TaxType implements Identifiable, Validatable {
    private String taxTypeId;
    private String taxCode;
    private String taxName;
    private BigDecimal rate;
    private String filingFrequency;
    private boolean active;

    public TaxType(String taxTypeId, String taxCode, String taxName, BigDecimal rate,
                   String filingFrequency, boolean active) {
        this.taxTypeId = taxTypeId;
        this.taxCode = taxCode;
        this.taxName = taxName;
        this.rate = rate;
        this.filingFrequency = filingFrequency;
        this.active = active;
    }

    public String getTaxTypeId() { return taxTypeId; }
    public String getTaxCode() { return taxCode; }
    public String getTaxName() { return taxName; }
    public BigDecimal getRate() { return rate; }
    public String getFilingFrequency() { return filingFrequency; }

    public void setTaxName(String taxName) { this.taxName = taxName; }
    public void setRate(BigDecimal rate) { this.rate = rate; }
    public void setFilingFrequency(String filingFrequency) { this.filingFrequency = filingFrequency; }
    public void setActive(boolean active) { this.active = active; }

    /**
     * Additional business operation (documented here):
     * expected tax = taxableAmount x rate / 100, rounded HALF_UP to two decimals.
     */
    public BigDecimal calculateTax(BigDecimal taxableAmount) {
        return taxableAmount.multiply(rate).divide(Validators.HUNDRED, 2, RoundingMode.HALF_UP);
    }

    @Override
    public String getId() {
        return taxTypeId;
    }

    @Override
    public String getDisplayName() {
        return taxName + " (" + taxCode + ")";
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public void validate() throws ValidationException {
        Validators.id("Tax type ID", taxTypeId, 3, 30);
        Validators.id("Tax code", taxCode, 2, 10);
        Validators.text("Tax name", taxName, 2, 60);
        Validators.checkRate("Tax rate", rate);
        Validators.choice("Filing frequency", filingFrequency, "MONTHLY", "QUARTERLY", "ANNUAL");
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- TAX TYPE ----");
        System.out.printf("  %-24s: %s%n", "Tax type ID", taxTypeId);
        System.out.printf("  %-24s: %s%n", "Tax code", taxCode);
        System.out.printf("  %-24s: %s%n", "Tax name", taxName);
        System.out.printf("  %-24s: %s%n", "Rate (%)", rate.toPlainString());
        System.out.printf("  %-24s: %s%n", "Filing frequency", filingFrequency);
        System.out.printf("  %-24s: %s%n", "Active", active ? "YES" : "NO");
    }

    @Override
    public String getSummary() {
        return "TAXTYPE | " + taxTypeId + " | " + taxCode + " | " + taxName + " | " + rate.toPlainString() + "% | "
                + filingFrequency + " | " + (active ? "ACTIVE" : "INACTIVE");
    }
}
