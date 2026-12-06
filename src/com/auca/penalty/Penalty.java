package com.auca.penalty;

import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Validators;
import com.auca.taxobligation.TaxObligation;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Concrete class: a penalty charged on an obligation (illustrative late-filing rate, not a legal rate). */
public class Penalty implements Identifiable, Validatable {
    public static final String LATE_FILING = "LATE_FILING";

    private String penaltyId;
    private TaxObligation obligation;
    private String penaltyType;
    private BigDecimal baseAmount;
    private BigDecimal penaltyRate;
    private BigDecimal penaltyAmount;

    public Penalty(String penaltyId, TaxObligation obligation, String penaltyType,
                   BigDecimal baseAmount, BigDecimal penaltyRate, BigDecimal penaltyAmount) {
        this.penaltyId = penaltyId;
        this.obligation = obligation;
        this.penaltyType = penaltyType;
        this.baseAmount = baseAmount;
        this.penaltyRate = penaltyRate;
        this.penaltyAmount = penaltyAmount;
    }

    public String getPenaltyId() { return penaltyId; }
    public TaxObligation getObligation() { return obligation; }
    public String getPenaltyType() { return penaltyType; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public BigDecimal getPenaltyRate() { return penaltyRate; }
    public BigDecimal getPenaltyAmount() { return penaltyAmount; }

    public void setPenaltyRate(BigDecimal penaltyRate) { this.penaltyRate = penaltyRate; }
    public void setPenaltyAmount(BigDecimal penaltyAmount) { this.penaltyAmount = penaltyAmount; }

    /** Additional business operation (documented here): baseAmount x penaltyRate / 100, HALF_UP, 2 decimals. */
    public static BigDecimal calculateAmount(BigDecimal baseAmount, BigDecimal penaltyRate) {
        return baseAmount.multiply(penaltyRate).divide(Validators.HUNDRED, 2, RoundingMode.HALF_UP);
    }

    @Override
    public String getId() {
        return penaltyId;
    }

    @Override
    public String getDisplayName() {
        return penaltyType + " penalty " + penaltyId;
    }

    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    public void validate() throws ValidationException {
        Validators.id("Penalty ID", penaltyId, 3, 30);
        if (obligation == null) {
            throw new ValidationException("A penalty needs an obligation.");
        }
        Validators.choice("Penalty type", penaltyType, LATE_FILING);
        Validators.checkMoney("Base amount", baseAmount, false);
        Validators.checkRate("Penalty rate", penaltyRate);
        Validators.checkMoney("Penalty amount", penaltyAmount, false);
        BigDecimal expected = calculateAmount(baseAmount, penaltyRate);
        if (penaltyAmount.subtract(expected).abs().compareTo(Validators.TOLERANCE) > 0) {
            throw new InvalidTaxCalculationException("Penalty amount " + penaltyAmount.toPlainString() + " does not match "
                    + expected.toPlainString() + " (base x rate / 100).");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- PENALTY ----");
        System.out.printf("  %-24s: %s%n", "Penalty ID", penaltyId);
        System.out.printf("  %-24s: %s%n", "Obligation", obligation.getDisplayName());
        System.out.printf("  %-24s: %s%n", "Penalty type", penaltyType);
        System.out.printf("  %-24s: %s%n", "Base amount", baseAmount.toPlainString());
        System.out.printf("  %-24s: %s%n", "Penalty rate (%)", penaltyRate.toPlainString());
        System.out.printf("  %-24s: %s%n", "Penalty amount", penaltyAmount.toPlainString());
    }

    @Override
    public String getSummary() {
        return "PENALTY | " + penaltyId + " | " + obligation.getObligationId() + " | " + penaltyType + " | base "
                + baseAmount.toPlainString() + " @ " + penaltyRate.toPlainString() + "% = " + penaltyAmount.toPlainString();
    }
}
