package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.DuplicateRecordException;
import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.OverpaymentException;
import com.auca.exceptions.PrerequisiteMissingException;
import com.auca.exceptions.RecordNotFoundException;
import com.auca.exceptions.UnauthorizedApprovalException;
import com.auca.exceptions.ValidationException;
import com.auca.penalty.Penalty;
import com.auca.revenueofficer.RevenueOfficer;
import com.auca.taxassessment.TaxAssessment;
import com.auca.taxclearance.TaxClearance;
import com.auca.taxdeclaration.TaxDeclaration;
import com.auca.taxobligation.TaxObligation;
import com.auca.taxpayment.TaxPayment;
import com.auca.taxrefund.TaxRefund;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Forms for money and decisions: payment, penalty, refund (+decision), clearance (+decision). */
final class MoneyForms {
    private MoneyForms() {
    }

    // ================================================================== TAX PAYMENT
    static final class PaymentForm extends Form {
        PaymentForm() {
            super("RECORD TAX PAYMENT",
                    new String[]{"IDENTIFICATION / PREREQUISITE", "PAYMENT DETAILS", "DATE, METHOD AND VALIDATION"},
                    new String[][]{
                        {"Payment ID", "String", "unique, 3-30, A-Z 0-9 - _", "1"},
                        {"Assessment", "TaxAssessment", "CONFIRMED assessment ID", "1"},
                        {"Payment reference", "String", "globally unique, 4-40, A-Z 0-9 - _", "2"},
                        {"Amount", "BigDecimal", "> 0, 2 dp, <= outstanding balance", "2"},
                        {"Payment date", "LocalDate", "YYYY-MM-DD, not future, >= assessment date", "3"},
                        {"Payment method", "String", "CASH/BANK_TRANSFER/MOBILE_MONEY/CARD", "3"}});
        }

        private TaxAssessment assessment() {
            return Store.findAssessment(val[1]);
        }

        @Override
        protected void beforeStart() throws Exception {
            Store.ensureRoom("tax payments", Store.paymentCount(), Store.CAP_PAYMENT);
        }

        @Override
        protected void onEnter(int s) {
            if (s == 2 && has(1)) {
                TaxAssessment a = assessment();
                System.out.println("  Assessment " + a.getAssessmentId() + ": total " + a.getTotalAssessed().toPlainString() + " + penalties "
                        + Store.penaltiesTotal(a.getDeclaration().getObligation()).toPlainString() + " - payments "
                        + Store.paymentsTotal(a).toPlainString() + " = OUTSTANDING " + Store.outstanding(a).toPlainString() + ".");
            }
        }

        @Override
        protected String registerPrerequisite(int i) {
            if (i != 1) return null;
            Form f = new TaxForms.AssessmentForm(null);
            if (!f.run()) return null;
            String id = f.savedKey;
            String c = Input.ask("  Confirm assessment " + id + " now so a payment can be recorded?  [1] Yes   [0] No : ");
            if (c.equals("1")) {
                new TaxForms.ConfirmAssessmentForm(id).run();
            }
            return id;
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String v = Validators.id("Payment ID", raw, 3, 30);
                    if (Store.paymentIdTaken(v)) throw new DuplicateRecordException("Payment ID " + v + " already exists.");
                    return v;
                }
                case 1: {
                    String key = raw.trim();
                    TaxAssessment a = Store.findAssessment(key);
                    if (a == null) throw new PrerequisiteMissingException("Assessment '" + key + "' does not exist.");
                    if (!TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                        throw new InvalidStatusTransitionException("Payments require a CONFIRMED assessment; " + a.getAssessmentId() + " is " + a.getStatus() + ".");
                    }
                    if (Store.outstanding(a).signum() <= 0) {
                        throw new OverpaymentException("Assessment " + a.getAssessmentId() + " has no outstanding balance (already fully paid).");
                    }
                    return a.getAssessmentId();
                }
                case 2: {
                    String v = Validators.id("Payment reference", raw, 4, 40);
                    if (Store.paymentReferenceTaken(v)) {
                        throw new DuplicateRecordException("Payment reference " + v + " was already used (references are unique globally).");
                    }
                    return v;
                }
                case 3: {
                    BigDecimal v = Validators.parseMoney("Payment amount", raw, false);
                    if (v.signum() <= 0) throw new ValidationException("Payment amount must be greater than zero.");
                    if (has(1)) {
                        BigDecimal out = Store.outstanding(assessment());
                        if (v.compareTo(out) > 0) {
                            throw new OverpaymentException("Payment " + v.toPlainString() + " exceeds the outstanding balance " + out.toPlainString() + ".");
                        }
                    }
                    return v.toPlainString();
                }
                case 4: {
                    LocalDate d = Validators.parseDate("Payment date", raw);
                    Validators.notFuture("Payment date", d);
                    if (has(1) && d.isBefore(assessment().getAssessmentDate())) {
                        throw new ValidationException("Payment date (" + d + ") cannot precede the assessment date (" + assessment().getAssessmentDate() + ").");
                    }
                    return d.toString();
                }
                default:
                    return Validators.choice("Payment method", raw, "CASH", "BANK_TRANSFER", "MOBILE_MONEY", "CARD");
            }
        }

        private void checkAll() throws Exception {
            TaxAssessment a = assessment();
            if (a == null) throw new RecordNotFoundException("Assessment " + val[1] + " no longer exists.");
            if (!TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                throw new InvalidStatusTransitionException("Payments require a CONFIRMED assessment; " + a.getAssessmentId() + " is " + a.getStatus() + ".");
            }
            if (Store.paymentReferenceTaken(val[2])) throw new DuplicateRecordException("Payment reference " + val[2] + " is already used.");
            BigDecimal out = Store.outstanding(a);
            if (money(3).compareTo(out) > 0) {
                throw new OverpaymentException("Payment " + val[3] + " exceeds the outstanding balance " + out.toPlainString() + ".");
            }
            if (date(4).isBefore(a.getAssessmentDate())) {
                throw new ValidationException("Payment date cannot precede the assessment date (" + a.getAssessmentDate() + ").");
            }
        }

        @Override
        protected void calculate() throws Exception {
            checkAll();
            BigDecimal out = Store.outstanding(assessment());
            say("Outstanding before: " + out.toPlainString() + " | this payment: " + val[3] + " | outstanding after: "
                    + out.subtract(money(3)).toPlainString() + (out.compareTo(money(3)) == 0 ? "  (assessment fully settled)" : "  (partial payment)"));
        }

        @Override
        protected void save() throws Exception {
            checkAll();
            TaxPayment p = new TaxPayment(val[0], assessment(), val[2], money(3), date(4), val[5]);
            p.validate();
            if (Store.paymentIdTaken(p.getPaymentId())) throw new DuplicateRecordException("Payment ID " + p.getPaymentId() + " already exists.");
            Store.add(p);
            System.out.println("  Payment " + p.getPaymentReference() + " of " + p.getAmount().toPlainString() + " recorded. New outstanding balance: "
                    + Store.outstanding(p.getAssessment()).toPlainString() + ".");
            savedKey = p.getPaymentId();
        }

        @Override
        protected void onCancel() {
            System.out.println("  Proof: payments on file = " + Store.paymentCount()
                    + (has(1) && assessment() != null ? "; outstanding balance of " + val[1] + " is still " + Store.outstanding(assessment()).toPlainString() : "")
                    + ". Nothing was saved.");
        }
    }

    // ================================================================== PENALTY
    static final class PenaltyForm extends Form {
        private final Penalty existing;

        PenaltyForm(Penalty existing) {
            super(existing == null ? "CALCULATE / RECORD PENALTY" : "UPDATE PENALTY",
                    new String[]{"IDENTIFICATION / PREREQUISITE", "PENALTY DETAILS", "VALIDATION / CALCULATIONS"},
                    new String[][]{
                        {"Penalty ID", "String", "unique, 3-30, A-Z 0-9 - _", "1"},
                        {"Obligation", "TaxObligation", "obligation ID with a LATE declaration", "1"},
                        {"Penalty type", "String", "LATE_FILING", "2"},
                        {"Base amount", "BigDecimal", "auto: declared tax of the late declaration", "3"},
                        {"Penalty rate (%)", "BigDecimal", "0-100, illustrative 5", "2"},
                        {"Penalty amount", "BigDecimal", "auto: base x rate / 100, HALF_UP", "3"}});
            this.existing = existing;
            lock(3, 5);
            if (existing != null) {
                val[0] = existing.getPenaltyId();
                val[1] = existing.getObligation().getObligationId();
                val[2] = existing.getPenaltyType();
                val[3] = existing.getBaseAmount().toPlainString();
                val[4] = existing.getPenaltyRate().toPlainString();
                val[5] = existing.getPenaltyAmount().toPlainString();
                lock(0, 1, 2);
            }
        }

        private TaxObligation obligation() {
            return Store.findObligation(val[1]);
        }

        @Override
        protected void beforeStart() throws Exception {
            if (existing == null) {
                Store.ensureRoom("penalties", Store.penaltyCount(), Store.CAP_PENALTY);
            }
        }

        @Override
        protected String registerPrerequisite(int i) {
            if (i == 1) {
                Form f = new TaxForms.ObligationForm(null);
                return f.run() ? f.savedKey : null;
            }
            if (i == 2) {
                Form f = new TaxForms.DeclarationForm(val[1]);
                return f.run() ? Penalty.LATE_FILING : null;
            }
            return null;
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String v = Validators.id("Penalty ID", raw, 3, 30);
                    if (Store.penaltyIdTaken(v)) throw new DuplicateRecordException("Penalty ID " + v + " already exists.");
                    return v;
                }
                case 1: {
                    String key = raw.trim();
                    TaxObligation o = Store.findObligation(key);
                    if (o == null) throw new PrerequisiteMissingException("Obligation '" + key + "' does not exist.");
                    return o.getObligationId();
                }
                case 2: {
                    String v = Validators.choice("Penalty type", raw, Penalty.LATE_FILING);
                    TaxObligation o = obligation();
                    TaxDeclaration d = Store.activeDeclaration(o);
                    if (d == null) {
                        throw new PrerequisiteMissingException("Obligation " + o.getObligationId() + " has no declaration yet; a late-filing penalty needs a declaration filed after the due date.");
                    }
                    if (!TaxDeclaration.LATE.equals(d.getStatus()) && !TaxDeclaration.ASSESSED.equals(d.getStatus())
                            || !d.isFiledLate()) {
                        throw new InvalidTaxCalculationException("Declaration " + d.getDeclarationId() + " was filed on time (" + d.getFilingDate()
                                + " <= due " + o.getDueDate() + "); no late-filing penalty applies.");
                    }
                    if (Store.findPenaltyFor(o, v, existing) != null) {
                        throw new DuplicateRecordException("A " + v + " penalty already exists for obligation " + o.getObligationId() + ".");
                    }
                    return v;
                }
                default:
                    return Validators.parseRate("Penalty rate", raw).toPlainString();
            }
        }

        private TaxDeclaration lateDeclaration() throws Exception {
            TaxObligation o = obligation();
            if (o == null) throw new RecordNotFoundException("Obligation " + val[1] + " no longer exists.");
            TaxDeclaration d = Store.activeDeclaration(o);
            if (d == null) throw new PrerequisiteMissingException("Obligation " + o.getObligationId() + " has no declaration.");
            if (!d.isFiledLate()) throw new InvalidTaxCalculationException("Declaration " + d.getDeclarationId() + " was filed on time; no late-filing penalty applies.");
            if (Store.findPenaltyFor(o, val[2], existing) != null) throw new DuplicateRecordException("A " + val[2] + " penalty already exists for obligation " + o.getObligationId() + ".");
            return d;
        }

        @Override
        protected void calculate() throws Exception {
            TaxDeclaration d = lateDeclaration();
            BigDecimal base = d.getDeclaredTax();
            BigDecimal amount = Penalty.calculateAmount(base, money(4));
            val[3] = base.toPlainString();
            val[5] = amount.toPlainString();
            say("Declaration " + d.getDeclarationId() + " was filed " + d.getFilingDate() + ", after the due date " + d.getObligation().getDueDate() + ".");
            say("Penalty = base " + val[3] + " x " + val[4] + "% / 100 = " + val[5] + " (HALF_UP, illustrative rate - not a legal rate).");
        }

        @Override
        protected void save() throws Exception {
            TaxDeclaration d = lateDeclaration();
            BigDecimal base = d.getDeclaredTax();
            BigDecimal amount = Penalty.calculateAmount(base, money(4));
            Penalty p = new Penalty(val[0], obligation(), val[2], base, money(4), amount);
            p.validate();
            if (existing == null) {
                if (Store.penaltyIdTaken(p.getPenaltyId())) throw new DuplicateRecordException("Penalty ID " + p.getPenaltyId() + " already exists.");
                Store.add(p);
                System.out.println("  Penalty " + p.getPenaltyId() + " of " + p.getPenaltyAmount().toPlainString() + " recorded on obligation " + p.getObligation().getObligationId() + ".");
            } else {
                existing.setPenaltyRate(p.getPenaltyRate());
                existing.setPenaltyAmount(p.getPenaltyAmount());
                System.out.println("  Penalty " + existing.getPenaltyId() + " updated to " + existing.getPenaltyAmount().toPlainString() + ".");
            }
            savedKey = p.getPenaltyId();
        }
    }

    // ================================================================== TAX REFUND (request)
    static final class RefundForm extends Form {
        private final TaxRefund existing;

        RefundForm(TaxRefund existing) {
            super(existing == null ? "REQUEST REFUND" : "UPDATE PENDING REFUND",
                    new String[]{"IDENTIFICATION / PREREQUISITE", "REFUND DETAILS", "DATE AND VALIDATION"},
                    new String[][]{
                        {"Refund ID", "String", "unique, 3-30, A-Z 0-9 - _", "1"},
                        {"Taxpayer", "RegisteredTaxpayer", "TIN", "1"},
                        {"Assessment", "TaxAssessment", "CONFIRMED assessment ID of this taxpayer", "2"},
                        {"Requested amount", "BigDecimal", "> 0, 2 dp, <= verified overpayment", "2"},
                        {"Request date", "LocalDate", "YYYY-MM-DD, not future", "3"},
                        {"Status", "String", "auto PENDING", "3"}});
            this.existing = existing;
            lock(5);
            val[5] = TaxRefund.PENDING;
            if (existing != null) {
                val[0] = existing.getRefundId();
                val[1] = existing.getTaxpayer().getTin();
                val[2] = existing.getAssessment().getAssessmentId();
                val[3] = existing.getRequestedAmount().toPlainString();
                val[4] = existing.getRequestDate().toString();
                lock(0, 1, 2, 4);
            }
        }

        private RegisteredTaxpayer taxpayer() {
            return Store.findTaxpayer(val[1]);
        }

        private TaxAssessment assessment() {
            return Store.findAssessment(val[2]);
        }

        @Override
        protected void beforeStart() throws Exception {
            if (existing == null) {
                Store.ensureRoom("tax refunds", Store.refundCount(), Store.CAP_REFUND);
            } else if (!TaxRefund.PENDING.equals(existing.getStatus())) {
                throw new InvalidStatusTransitionException("Refund " + existing.getRefundId() + " is " + existing.getStatus() + " and can no longer be updated.");
            }
        }

        @Override
        protected void onEnter(int s) {
            if (s != 2 || !has(1)) return;
            boolean any = false;
            for (int k = 0; k < Store.assessmentCount(); k++) {
                TaxAssessment a = Store.assessments()[k];
                if (a.getDeclaration().getObligation().getTaxpayer() == taxpayer() && TaxAssessment.CONFIRMED.equals(a.getStatus())
                        && Store.overpayment(a).signum() > 0) {
                    System.out.println("  Assessment " + a.getAssessmentId() + " has a verified overpayment of " + Store.overpayment(a).toPlainString() + ".");
                    any = true;
                }
            }
            if (!any) {
                System.out.println("  Note: no assessment of this taxpayer currently has a verified overpayment.");
            }
        }

        @Override
        protected String registerPrerequisite(int i) {
            if (i == 1) return PartyForms.registerTaxpayerNow();
            if (i == 2) {
                Form f = new TaxForms.AssessmentForm(null);
                return f.run() ? f.savedKey : null;
            }
            return null;
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String v = Validators.id("Refund ID", raw, 3, 30);
                    if (Store.refundIdTaken(v)) throw new DuplicateRecordException("Refund ID " + v + " already exists.");
                    return v;
                }
                case 1: {
                    String key = raw.trim();
                    RegisteredTaxpayer t = Store.findTaxpayer(key);
                    if (t == null) throw new PrerequisiteMissingException("Taxpayer '" + key + "' is not registered (enter a 9-digit TIN).");
                    return t.getTin();
                }
                case 2: {
                    String key = raw.trim();
                    TaxAssessment a = Store.findAssessment(key);
                    if (a == null) throw new PrerequisiteMissingException("Assessment '" + key + "' does not exist.");
                    if (a.getDeclaration().getObligation().getTaxpayer() != taxpayer()) {
                        throw new ValidationException("Assessment " + a.getAssessmentId() + " does not belong to taxpayer " + val[1] + ".");
                    }
                    if (!TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                        throw new InvalidStatusTransitionException("Assessment " + a.getAssessmentId() + " is " + a.getStatus() + "; refunds need a CONFIRMED assessment.");
                    }
                    TaxRefund pending = Store.pendingRefund(a, existing);
                    if (pending != null) {
                        throw new DuplicateRecordException("A pending refund (" + pending.getRefundId() + ") already exists for assessment " + a.getAssessmentId() + ".");
                    }
                    if (Store.overpayment(a).signum() <= 0) {
                        throw new OverpaymentException("Assessment " + a.getAssessmentId() + " has no verified overpayment (balance "
                                + Store.balance(a).toPlainString() + "); a refund cannot be requested.");
                    }
                    return a.getAssessmentId();
                }
                case 3: {
                    BigDecimal v = Validators.parseMoney("Requested amount", raw, false);
                    if (v.signum() <= 0) throw new ValidationException("Requested refund amount must be greater than zero.");
                    if (has(2)) {
                        BigDecimal over = Store.overpayment(assessment());
                        if (v.compareTo(over) > 0) {
                            throw new OverpaymentException("Requested refund " + v.toPlainString() + " exceeds the verified overpayment " + over.toPlainString() + ".");
                        }
                    }
                    return v.toPlainString();
                }
                default: {
                    LocalDate d = Validators.parseDate("Request date", raw);
                    Validators.notFuture("Request date", d);
                    return d.toString();
                }
            }
        }

        private void checkAll() throws Exception {
            RegisteredTaxpayer t = taxpayer();
            TaxAssessment a = assessment();
            if (t == null || a == null) throw new RecordNotFoundException("The taxpayer or assessment no longer exists.");
            if (a.getDeclaration().getObligation().getTaxpayer() != t) throw new ValidationException("The assessment does not belong to this taxpayer.");
            if (!TaxAssessment.CONFIRMED.equals(a.getStatus())) throw new InvalidStatusTransitionException("Assessment " + a.getAssessmentId() + " is " + a.getStatus() + ".");
            TaxRefund pending = Store.pendingRefund(a, existing);
            if (pending != null) throw new DuplicateRecordException("A pending refund (" + pending.getRefundId() + ") already exists for this assessment.");
            BigDecimal over = Store.overpayment(a);
            if (over.signum() <= 0) throw new OverpaymentException("No verified overpayment exists for assessment " + a.getAssessmentId() + ".");
            if (money(3).compareTo(over) > 0) throw new OverpaymentException("Requested refund " + val[3] + " exceeds the verified overpayment " + over.toPlainString() + ".");
            if (date(4).isBefore(a.getAssessmentDate())) throw new ValidationException("Request date cannot precede the assessment date (" + a.getAssessmentDate() + ").");
        }

        @Override
        protected void calculate() throws Exception {
            checkAll();
            BigDecimal over = Store.overpayment(assessment());
            say("Verified overpayment " + over.toPlainString() + "; requested " + val[3] + "; remaining after refund " + over.subtract(money(3)).toPlainString() + ".");
            say("Status will be PENDING until an active officer with a sufficient approval limit decides it.");
        }

        @Override
        protected void save() throws Exception {
            checkAll();
            TaxRefund r = new TaxRefund(val[0], taxpayer(), assessment(), money(3), date(4));
            r.validate();
            if (existing == null) {
                if (Store.refundIdTaken(r.getRefundId())) throw new DuplicateRecordException("Refund ID " + r.getRefundId() + " already exists.");
                Store.add(r);
                System.out.println("  Refund request " + r.getRefundId() + " saved as PENDING.");
            } else {
                existing.setRequestedAmount(r.getRequestedAmount());
                System.out.println("  Refund request " + existing.getRefundId() + " updated.");
            }
            savedKey = r.getRefundId();
        }

        @Override
        protected void onCancel() {
            System.out.println("  Proof: refunds on file = " + Store.refundCount()
                    + (has(2) && assessment() != null ? "; overpayment of " + val[2] + " is still " + Store.overpayment(assessment()).toPlainString() : "")
                    + ". Nothing was saved.");
        }
    }

    // ================================================================== REFUND DECISION (approve / reject)
    static final class RefundDecisionForm extends Form {
        RefundDecisionForm() {
            super("APPROVE / REJECT REFUND",
                    new String[]{"SELECT PENDING REFUND", "OFFICER AND DECISION", "AUTHORIZATION CHECKS"},
                    new String[][]{
                        {"Refund ID", "TaxRefund", "a PENDING refund", "1"},
                        {"Officer staff number", "RevenueOfficer", "ACTIVE officer", "2"},
                        {"Decision", "String", "APPROVE or REJECT", "2"}});
        }

        @Override
        protected String registerPrerequisite(int i) {
            if (i == 0) {
                Form f = new RefundForm(null);
                return f.run() ? f.savedKey : null;
            }
            if (i == 1) return PartyForms.registerOfficerNow();
            return null;
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String key = raw.trim();
                    TaxRefund r = Store.findRefund(key);
                    if (r == null) throw new PrerequisiteMissingException("Refund '" + key + "' does not exist.");
                    if (!TaxRefund.PENDING.equals(r.getStatus())) {
                        throw new InvalidStatusTransitionException("Refund " + r.getRefundId() + " is " + r.getStatus() + "; only PENDING refunds can be decided.");
                    }
                    return r.getRefundId();
                }
                case 1: {
                    String key = raw.trim();
                    RevenueOfficer o = Store.findOfficer(key);
                    if (o == null) throw new PrerequisiteMissingException("Officer '" + key + "' is not registered.");
                    if (!o.isActive()) {
                        throw new UnauthorizedApprovalException("Officer " + o.getStaffNumber() + " is not active and cannot decide refunds.");
                    }
                    return o.getStaffNumber();
                }
                default:
                    return Validators.choice("Decision", raw, "APPROVE", "REJECT");
            }
        }

        private void checkAll() throws Exception {
            TaxRefund r = Store.findRefund(val[0]);
            RevenueOfficer o = Store.findOfficer(val[1]);
            if (r == null || o == null) throw new RecordNotFoundException("The refund or officer no longer exists.");
            Validators.checkTransition("REFUND", r.getStatus(), val[2].equals("APPROVE") ? "APPROVED" : "REJECTED");
            if (!o.isActive()) throw new UnauthorizedApprovalException("Officer " + o.getStaffNumber() + " is not active.");
            if (val[2].equals("APPROVE")) {
                TaxAssessment a = r.getAssessment();
                if (a == null) throw new UnauthorizedApprovalException("A refund cannot be approved without its supporting assessment.");
                BigDecimal over = Store.overpayment(a);
                if (over.signum() <= 0 || r.getRequestedAmount().compareTo(over) > 0) {
                    throw new OverpaymentException("The verified overpayment (" + over.toPlainString() + ") no longer covers the requested "
                            + r.getRequestedAmount().toPlainString() + "; the refund cannot be approved.");
                }
                if (!o.canApprove(r.getRequestedAmount())) {
                    throw new UnauthorizedApprovalException("Requested refund " + r.getRequestedAmount().toPlainString() + " exceeds the approval limit "
                            + o.getApprovalLimit().toPlainString() + " of officer " + o.getStaffNumber() + ".");
                }
            }
        }

        @Override
        protected void calculate() throws Exception {
            checkAll();
            TaxRefund r = Store.findRefund(val[0]);
            RevenueOfficer o = Store.findOfficer(val[1]);
            say("Refund " + r.getRefundId() + " requests " + r.getRequestedAmount().toPlainString() + "; officer " + o.getStaffNumber()
                    + " is ACTIVE with approval limit " + o.getApprovalLimit().toPlainString() + ".");
            if (val[2].equals("APPROVE")) {
                say("Verified overpayment available: " + Store.overpayment(r.getAssessment()).toPlainString() + " - supporting assessment and overpayment confirmed.");
            }
        }

        @Override
        protected void save() throws Exception {
            checkAll();
            TaxRefund r = Store.findRefund(val[0]);
            RevenueOfficer o = Store.findOfficer(val[1]);
            r.setStatus(val[2].equals("APPROVE") ? TaxRefund.APPROVED : TaxRefund.REJECTED);
            r.setApprovedBy(o);
            r.setApprovalDate(LocalDate.now());
            System.out.println("  Refund " + r.getRefundId() + " is now " + r.getStatus() + " (decided by " + o.getStaffNumber() + ").");
            savedKey = r.getRefundId();
        }

        @Override
        protected void onCancel() {
            System.out.println("  Proof: no refund status was changed.");
        }
    }

    // ================================================================== TAX CLEARANCE (request)
    static final class ClearanceForm extends Form {
        private final TaxClearance existing;

        ClearanceForm(TaxClearance existing) {
            super(existing == null ? "REQUEST TAX CLEARANCE" : "UPDATE PENDING CLEARANCE",
                    new String[]{"IDENTIFICATION / PREREQUISITE", "REQUEST DETAILS", "ELIGIBILITY PREVIEW"},
                    new String[][]{
                        {"Clearance ID", "String", "unique, 3-30, A-Z 0-9 - _", "1"},
                        {"Taxpayer", "RegisteredTaxpayer", "TIN", "1"},
                        {"Request date", "LocalDate", "YYYY-MM-DD, not future", "2"},
                        {"Expiry date", "LocalDate", "YYYY-MM-DD, after request date", "2"},
                        {"Status", "String", "auto PENDING", "3"},
                        {"Approved by", "RevenueOfficer", "auto: set when decided", "3"}});
            this.existing = existing;
            lock(4, 5);
            val[4] = TaxClearance.PENDING;
            val[5] = "(none yet)";
            if (existing != null) {
                val[0] = existing.getClearanceId();
                val[1] = existing.getTaxpayer().getTin();
                val[2] = existing.getRequestDate().toString();
                val[3] = existing.getExpiryDate().toString();
                lock(0, 1, 2);
            }
        }

        private RegisteredTaxpayer taxpayer() {
            return Store.findTaxpayer(val[1]);
        }

        @Override
        protected void beforeStart() throws Exception {
            if (existing == null) {
                Store.ensureRoom("tax clearances", Store.clearanceCount(), Store.CAP_CLEARANCE);
            } else if (!TaxClearance.PENDING.equals(existing.getStatus())) {
                throw new InvalidStatusTransitionException("Clearance " + existing.getClearanceId() + " is " + existing.getStatus() + " and can no longer be updated.");
            }
        }

        @Override
        protected String registerPrerequisite(int i) {
            return i == 1 ? PartyForms.registerTaxpayerNow() : null;
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String v = Validators.id("Clearance ID", raw, 3, 30);
                    if (Store.clearanceIdTaken(v)) throw new DuplicateRecordException("Clearance ID " + v + " already exists.");
                    return v;
                }
                case 1: {
                    String key = raw.trim();
                    RegisteredTaxpayer t = Store.findTaxpayer(key);
                    if (t == null) throw new PrerequisiteMissingException("Taxpayer '" + key + "' is not registered (enter a 9-digit TIN).");
                    TaxClearance pending = Store.pendingClearance(t, existing);
                    if (pending != null) {
                        throw new DuplicateRecordException("Taxpayer " + t.getTin() + " already has a pending clearance request (" + pending.getClearanceId() + ").");
                    }
                    return t.getTin();
                }
                case 2: {
                    LocalDate d = Validators.parseDate("Request date", raw);
                    Validators.notFuture("Request date", d);
                    if (has(3) && !date(3).isAfter(d)) throw new ValidationException("Request date (" + d + ") must be before the expiry date (" + val[3] + ").");
                    return d.toString();
                }
                default: {
                    LocalDate d = Validators.parseDate("Expiry date", raw);
                    if (has(2) && !d.isAfter(date(2))) throw new ValidationException("Expiry date (" + d + ") must be after the request date (" + val[2] + ").");
                    return d.toString();
                }
            }
        }

        private void checkAll() throws Exception {
            if (taxpayer() == null) throw new RecordNotFoundException("Taxpayer " + val[1] + " no longer exists.");
            if (!date(3).isAfter(date(2))) throw new ValidationException("Expiry date (" + val[3] + ") must be after the request date (" + val[2] + ").");
            TaxClearance pending = Store.pendingClearance(taxpayer(), existing);
            if (pending != null) throw new DuplicateRecordException("Taxpayer already has a pending clearance request (" + pending.getClearanceId() + ").");
        }

        @Override
        protected void calculate() throws Exception {
            checkAll();
            String blockers = Store.clearanceBlockers(taxpayer());
            if (blockers.isEmpty()) {
                say("Preview: the taxpayer meets every clearance condition today (active, no overdue unpaid obligations, no unresolved declarations).");
            } else {
                say("Preview: clearance could NOT be approved today because:");
                System.out.print(blockers);
                say("The request can still be filed; an officer decides it later (menu 15 -> decide).");
            }
        }

        @Override
        protected void save() throws Exception {
            checkAll();
            TaxClearance c = new TaxClearance(val[0], taxpayer(), date(2), date(3));
            c.validate();
            if (existing == null) {
                if (Store.clearanceIdTaken(c.getClearanceId())) throw new DuplicateRecordException("Clearance ID " + c.getClearanceId() + " already exists.");
                Store.add(c);
                System.out.println("  Clearance request " + c.getClearanceId() + " saved as PENDING.");
            } else {
                existing.setExpiryDate(c.getExpiryDate());
                System.out.println("  Clearance request " + existing.getClearanceId() + " updated.");
            }
            savedKey = c.getClearanceId();
        }
    }

    // ================================================================== CLEARANCE DECISION (issue / reject)
    static final class ClearanceDecisionForm extends Form {
        ClearanceDecisionForm() {
            super("ISSUE / REJECT TAX CLEARANCE",
                    new String[]{"SELECT PENDING CLEARANCE", "OFFICER AND DECISION", "ELIGIBILITY CHECKS"},
                    new String[][]{
                        {"Clearance ID", "TaxClearance", "a PENDING clearance", "1"},
                        {"Officer staff number", "RevenueOfficer", "ACTIVE officer", "2"},
                        {"Decision", "String", "APPROVE or REJECT", "2"}});
        }

        @Override
        protected String registerPrerequisite(int i) {
            if (i == 0) {
                Form f = new ClearanceForm(null);
                return f.run() ? f.savedKey : null;
            }
            if (i == 1) return PartyForms.registerOfficerNow();
            return null;
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String key = raw.trim();
                    TaxClearance c = Store.findClearance(key);
                    if (c == null) throw new PrerequisiteMissingException("Clearance '" + key + "' does not exist.");
                    if (!TaxClearance.PENDING.equals(c.getStatus())) {
                        throw new InvalidStatusTransitionException("Clearance " + c.getClearanceId() + " is " + c.getStatus() + "; only PENDING requests can be decided.");
                    }
                    return c.getClearanceId();
                }
                case 1: {
                    String key = raw.trim();
                    RevenueOfficer o = Store.findOfficer(key);
                    if (o == null) throw new PrerequisiteMissingException("Officer '" + key + "' is not registered.");
                    if (!o.isActive()) throw new UnauthorizedApprovalException("Officer " + o.getStaffNumber() + " is not active and cannot decide clearances.");
                    return o.getStaffNumber();
                }
                default:
                    return Validators.choice("Decision", raw, "APPROVE", "REJECT");
            }
        }

        private void checkAll() throws Exception {
            TaxClearance c = Store.findClearance(val[0]);
            RevenueOfficer o = Store.findOfficer(val[1]);
            if (c == null || o == null) throw new RecordNotFoundException("The clearance or officer no longer exists.");
            Validators.checkTransition("CLEARANCE", c.getStatus(), val[2].equals("APPROVE") ? "APPROVED" : "REJECTED");
            if (!o.isActive()) throw new UnauthorizedApprovalException("Officer " + o.getStaffNumber() + " is not active.");
            if (val[2].equals("APPROVE")) {
                if (!c.getExpiryDate().isAfter(c.getRequestDate())) {
                    throw new ValidationException("Expiry date must be after the request date.");
                }
                String blockers = Store.clearanceBlockers(c.getTaxpayer());
                if (!blockers.isEmpty()) {
                    throw new PrerequisiteMissingException("Clearance cannot be APPROVED for TIN " + c.getTaxpayer().getTin() + " because:\n" + blockers
                            + "  Settle these items first, or choose REJECT.");
                }
            }
        }

        @Override
        protected void calculate() throws Exception {
            checkAll();
            if (val[2].equals("APPROVE")) {
                say("The taxpayer is active, has no overdue unpaid obligations and no unresolved declarations - clearance may be APPROVED.");
            } else {
                say("The request will be REJECTED (no eligibility conditions are needed to reject).");
            }
        }

        @Override
        protected void save() throws Exception {
            checkAll();
            TaxClearance c = Store.findClearance(val[0]);
            RevenueOfficer o = Store.findOfficer(val[1]);
            c.setStatus(val[2].equals("APPROVE") ? TaxClearance.APPROVED : TaxClearance.REJECTED);
            c.setApprovedBy(o);
            System.out.println("  Clearance " + c.getClearanceId() + " is now " + c.getStatus() + " (decided by " + o.getStaffNumber() + ").");
            savedKey = c.getClearanceId();
        }

        @Override
        protected void onCancel() {
            System.out.println("  Proof: no clearance status was changed.");
        }
    }
}
