package com.auca.taxpayment;

import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Validators;
import com.auca.taxassessment.TaxAssessment;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Concrete class: one (possibly partial) payment against a confirmed assessment. */
public class TaxPayment implements Identifiable, Validatable {
    private String paymentId;
    private TaxAssessment assessment;
    private String paymentReference;
    private BigDecimal amount;
    private LocalDate paymentDate;
    private String paymentMethod;

    public TaxPayment(String paymentId, TaxAssessment assessment, String paymentReference,
                      BigDecimal amount, LocalDate paymentDate, String paymentMethod) {
        this.paymentId = paymentId;
        this.assessment = assessment;
        this.paymentReference = paymentReference;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.paymentMethod = paymentMethod;
    }

    public String getPaymentId() { return paymentId; }
    public TaxAssessment getAssessment() { return assessment; }
    public String getPaymentReference() { return paymentReference; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getPaymentDate() { return paymentDate; }
    public String getPaymentMethod() { return paymentMethod; }

    @Override
    public String getId() {
        return paymentId;
    }

    @Override
    public String getDisplayName() {
        return "Payment " + paymentReference;
    }

    /** A recorded payment is always a confirmed payment. */
    @Override
    public boolean isActive() {
        return true;
    }

    @Override
    public void validate() throws ValidationException {
        Validators.id("Payment ID", paymentId, 3, 30);
        if (assessment == null) {
            throw new ValidationException("A payment needs an assessment.");
        }
        Validators.id("Payment reference", paymentReference, 4, 40);
        Validators.checkMoney("Payment amount", amount, false);
        if (amount.signum() <= 0) {
            throw new ValidationException("Payment amount must be greater than zero.");
        }
        Validators.notFuture("Payment date", paymentDate);
        if (paymentDate.isBefore(assessment.getAssessmentDate())) {
            throw new ValidationException("Payment date (" + paymentDate + ") cannot precede the assessment date (" + assessment.getAssessmentDate() + ").");
        }
        Validators.choice("Payment method", paymentMethod, "CASH", "BANK_TRANSFER", "MOBILE_MONEY", "CARD");
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- TAX PAYMENT ----");
        System.out.printf("  %-24s: %s%n", "Payment ID", paymentId);
        System.out.printf("  %-24s: %s%n", "Assessment", assessment.getDisplayName());
        System.out.printf("  %-24s: %s%n", "Payment reference", paymentReference);
        System.out.printf("  %-24s: %s%n", "Amount", amount.toPlainString());
        System.out.printf("  %-24s: %s%n", "Payment date", paymentDate);
        System.out.printf("  %-24s: %s%n", "Payment method", paymentMethod);
    }

    @Override
    public String getSummary() {
        return "PAYMENT | " + paymentId + " | ref " + paymentReference + " | " + assessment.getAssessmentId() + " | "
                + amount.toPlainString() + " | " + paymentDate + " | " + paymentMethod;
    }
}
