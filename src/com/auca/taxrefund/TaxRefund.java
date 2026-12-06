package com.auca.taxrefund;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Validators;
import com.auca.revenueofficer.RevenueOfficer;
import com.auca.taxassessment.TaxAssessment;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Concrete class: a request to get an overpayment back. The approving officer and
 * approval date are additional fields filled in when the refund is decided.
 */
public class TaxRefund implements Identifiable, Validatable {
    public static final String PENDING = "PENDING";
    public static final String APPROVED = "APPROVED";
    public static final String REJECTED = "REJECTED";

    private String refundId;
    private RegisteredTaxpayer taxpayer;
    private TaxAssessment assessment;
    private BigDecimal requestedAmount;
    private LocalDate requestDate;
    private String status;
    private RevenueOfficer approvedBy;
    private LocalDate approvalDate;

    /** Constructor chaining: a new request is always PENDING. */
    public TaxRefund(String refundId, RegisteredTaxpayer taxpayer, TaxAssessment assessment,
                     BigDecimal requestedAmount, LocalDate requestDate) {
        this(refundId, taxpayer, assessment, requestedAmount, requestDate, PENDING);
    }

    public TaxRefund(String refundId, RegisteredTaxpayer taxpayer, TaxAssessment assessment,
                     BigDecimal requestedAmount, LocalDate requestDate, String status) {
        this.refundId = refundId;
        this.taxpayer = taxpayer;
        this.assessment = assessment;
        this.requestedAmount = requestedAmount;
        this.requestDate = requestDate;
        this.status = status;
    }

    public String getRefundId() { return refundId; }
    public RegisteredTaxpayer getTaxpayer() { return taxpayer; }
    public TaxAssessment getAssessment() { return assessment; }
    public BigDecimal getRequestedAmount() { return requestedAmount; }
    public LocalDate getRequestDate() { return requestDate; }
    public String getStatus() { return status; }
    public RevenueOfficer getApprovedBy() { return approvedBy; }
    public LocalDate getApprovalDate() { return approvalDate; }

    public void setRequestedAmount(BigDecimal requestedAmount) { this.requestedAmount = requestedAmount; }
    public void setStatus(String status) { this.status = status; }
    public void setApprovedBy(RevenueOfficer approvedBy) { this.approvedBy = approvedBy; }
    public void setApprovalDate(LocalDate approvalDate) { this.approvalDate = approvalDate; }

    @Override
    public String getId() {
        return refundId;
    }

    @Override
    public String getDisplayName() {
        return "Refund " + refundId;
    }

    @Override
    public boolean isActive() {
        return !REJECTED.equals(status);
    }

    @Override
    public void validate() throws ValidationException {
        Validators.id("Refund ID", refundId, 3, 30);
        if (taxpayer == null || assessment == null) {
            throw new ValidationException("A refund needs a taxpayer and a supporting assessment.");
        }
        if (assessment.getDeclaration().getObligation().getTaxpayer() != taxpayer) {
            throw new ValidationException("The assessment does not belong to this taxpayer.");
        }
        Validators.checkMoney("Requested amount", requestedAmount, false);
        if (requestedAmount.signum() <= 0) {
            throw new ValidationException("Requested refund amount must be greater than zero.");
        }
        Validators.notFuture("Request date", requestDate);
        Validators.choice("Refund status", status, PENDING, APPROVED, REJECTED);
        if (APPROVED.equals(status) && approvedBy == null) {
            throw new ValidationException("An approved refund must store the approving officer.");
        }
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- TAX REFUND ----");
        System.out.printf("  %-24s: %s%n", "Refund ID", refundId);
        System.out.printf("  %-24s: %s%n", "Taxpayer", taxpayer.getDisplayName());
        System.out.printf("  %-24s: %s%n", "Assessment", assessment.getDisplayName());
        System.out.printf("  %-24s: %s%n", "Requested amount", requestedAmount.toPlainString());
        System.out.printf("  %-24s: %s%n", "Request date", requestDate);
        System.out.printf("  %-24s: %s%n", "Status", status);
        System.out.printf("  %-24s: %s%n", "Decided by", approvedBy == null ? "(not decided yet)" : approvedBy.getDisplayName() + " on " + approvalDate);
    }

    @Override
    public String getSummary() {
        return "REFUND | " + refundId + " | TIN " + taxpayer.getTin() + " | " + assessment.getAssessmentId() + " | "
                + requestedAmount.toPlainString() + " | " + requestDate + " | " + status;
    }
}
