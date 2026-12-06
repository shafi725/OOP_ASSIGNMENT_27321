package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.abstracts.TaxParty;
import com.auca.corporatetaxpayer.CorporateTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.individualtaxpayer.IndividualTaxpayer;
import com.auca.interfaces.Identifiable;
import com.auca.penalty.Penalty;
import com.auca.revenueofficer.RevenueOfficer;
import com.auca.taxassessment.TaxAssessment;
import com.auca.taxclearance.TaxClearance;
import com.auca.taxdeclaration.TaxDeclaration;
import com.auca.taxobligation.TaxObligation;
import com.auca.taxpayment.TaxPayment;
import com.auca.taxrefund.TaxRefund;
import com.auca.taxtype.TaxType;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * All records live here in fixed-size typed arrays with integer counters.
 * No List/Map/Set/Stream/collection is used anywhere in the project.
 */
public final class Store {
    public static final int CAP_INDIVIDUAL = 100;
    public static final int CAP_CORPORATE = 100;
    public static final int CAP_OFFICER = 50;
    public static final int CAP_TAXTYPE = 30;
    public static final int CAP_OBLIGATION = 300;
    public static final int CAP_DECLARATION = 300;
    public static final int CAP_ASSESSMENT = 300;
    public static final int CAP_PAYMENT = 300;
    public static final int CAP_PENALTY = 200;
    public static final int CAP_REFUND = 100;
    public static final int CAP_CLEARANCE = 100;

    private static final IndividualTaxpayer[] individuals = new IndividualTaxpayer[CAP_INDIVIDUAL];
    private static final CorporateTaxpayer[] corporates = new CorporateTaxpayer[CAP_CORPORATE];
    private static final RevenueOfficer[] officers = new RevenueOfficer[CAP_OFFICER];
    private static final TaxType[] taxTypes = new TaxType[CAP_TAXTYPE];
    private static final TaxObligation[] obligations = new TaxObligation[CAP_OBLIGATION];
    private static final TaxDeclaration[] declarations = new TaxDeclaration[CAP_DECLARATION];
    private static final TaxAssessment[] assessments = new TaxAssessment[CAP_ASSESSMENT];
    private static final TaxPayment[] payments = new TaxPayment[CAP_PAYMENT];
    private static final Penalty[] penalties = new Penalty[CAP_PENALTY];
    private static final TaxRefund[] refunds = new TaxRefund[CAP_REFUND];
    private static final TaxClearance[] clearances = new TaxClearance[CAP_CLEARANCE];

    private static int nIndividual;
    private static int nCorporate;
    private static int nOfficer;
    private static int nTaxType;
    private static int nObligation;
    private static int nDeclaration;
    private static int nAssessment;
    private static int nPayment;
    private static int nPenalty;
    private static int nRefund;
    private static int nClearance;

    private Store() {
    }

    // ------------------------------------------------------------------ accessors
    public static IndividualTaxpayer[] individuals() { return individuals; }
    public static int individualCount() { return nIndividual; }
    public static CorporateTaxpayer[] corporates() { return corporates; }
    public static int corporateCount() { return nCorporate; }
    public static RevenueOfficer[] officers() { return officers; }
    public static int officerCount() { return nOfficer; }
    public static TaxType[] taxTypes() { return taxTypes; }
    public static int taxTypeCount() { return nTaxType; }
    public static TaxObligation[] obligations() { return obligations; }
    public static int obligationCount() { return nObligation; }
    public static TaxDeclaration[] declarations() { return declarations; }
    public static int declarationCount() { return nDeclaration; }
    public static TaxAssessment[] assessments() { return assessments; }
    public static int assessmentCount() { return nAssessment; }
    public static TaxPayment[] payments() { return payments; }
    public static int paymentCount() { return nPayment; }
    public static Penalty[] penalties() { return penalties; }
    public static int penaltyCount() { return nPenalty; }
    public static TaxRefund[] refunds() { return refunds; }
    public static int refundCount() { return nRefund; }
    public static TaxClearance[] clearances() { return clearances; }
    public static int clearanceCount() { return nClearance; }

    // ------------------------------------------------------------------ capacity + add
    /** Clear message (no data is touched) when an array is full. */
    public static void ensureRoom(String what, int count, int capacity) throws ValidationException {
        if (count >= capacity) {
            throw new ValidationException("Storage for " + what + " is full (" + capacity + " records). Nothing was changed.");
        }
    }

    public static void add(IndividualTaxpayer r) throws ValidationException {
        ensureRoom("individual taxpayers", nIndividual, CAP_INDIVIDUAL);
        individuals[nIndividual++] = r;
    }

    public static void add(CorporateTaxpayer r) throws ValidationException {
        ensureRoom("corporate taxpayers", nCorporate, CAP_CORPORATE);
        corporates[nCorporate++] = r;
    }

    public static void add(RevenueOfficer r) throws ValidationException {
        ensureRoom("revenue officers", nOfficer, CAP_OFFICER);
        officers[nOfficer++] = r;
    }

    public static void add(TaxType r) throws ValidationException {
        ensureRoom("tax types", nTaxType, CAP_TAXTYPE);
        taxTypes[nTaxType++] = r;
    }

    public static void add(TaxObligation r) throws ValidationException {
        ensureRoom("tax obligations", nObligation, CAP_OBLIGATION);
        obligations[nObligation++] = r;
    }

    public static void add(TaxDeclaration r) throws ValidationException {
        ensureRoom("tax declarations", nDeclaration, CAP_DECLARATION);
        declarations[nDeclaration++] = r;
    }

    public static void add(TaxAssessment r) throws ValidationException {
        ensureRoom("tax assessments", nAssessment, CAP_ASSESSMENT);
        assessments[nAssessment++] = r;
    }

    public static void add(TaxPayment r) throws ValidationException {
        ensureRoom("tax payments", nPayment, CAP_PAYMENT);
        payments[nPayment++] = r;
    }

    public static void add(Penalty r) throws ValidationException {
        ensureRoom("penalties", nPenalty, CAP_PENALTY);
        penalties[nPenalty++] = r;
    }

    public static void add(TaxRefund r) throws ValidationException {
        ensureRoom("tax refunds", nRefund, CAP_REFUND);
        refunds[nRefund++] = r;
    }

    public static void add(TaxClearance r) throws ValidationException {
        ensureRoom("tax clearances", nClearance, CAP_CLEARANCE);
        clearances[nClearance++] = r;
    }

    // ------------------------------------------------------------------ uniqueness ("except" = record being updated)
    public static boolean partyIdTaken(String id, Object except) {
        for (int i = 0; i < nIndividual; i++) {
            if (individuals[i] != except && individuals[i].getPartyId().equalsIgnoreCase(id)) return true;
        }
        for (int i = 0; i < nCorporate; i++) {
            if (corporates[i] != except && corporates[i].getPartyId().equalsIgnoreCase(id)) return true;
        }
        for (int i = 0; i < nOfficer; i++) {
            if (officers[i] != except && officers[i].getPartyId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    /** TIN must be unique across BOTH taxpayer types. */
    public static boolean tinTaken(String tin, Object except) {
        for (int i = 0; i < nIndividual; i++) {
            if (individuals[i] != except && individuals[i].getTin().equals(tin)) return true;
        }
        for (int i = 0; i < nCorporate; i++) {
            if (corporates[i] != except && corporates[i].getTin().equals(tin)) return true;
        }
        return false;
    }

    public static boolean nationalIdTaken(String nid, Object except) {
        for (int i = 0; i < nIndividual; i++) {
            if (individuals[i] != except && individuals[i].getNationalId().equals(nid)) return true;
        }
        return false;
    }

    public static boolean companyNoTaken(String no, Object except) {
        for (int i = 0; i < nCorporate; i++) {
            if (corporates[i] != except && corporates[i].getCompanyRegistrationNo().equals(no)) return true;
        }
        return false;
    }

    public static boolean staffNoTaken(String no, Object except) {
        for (int i = 0; i < nOfficer; i++) {
            if (officers[i] != except && officers[i].getStaffNumber().equalsIgnoreCase(no)) return true;
        }
        return false;
    }

    public static boolean taxTypeIdTaken(String id, Object except) {
        for (int i = 0; i < nTaxType; i++) {
            if (taxTypes[i] != except && taxTypes[i].getTaxTypeId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    public static boolean taxCodeTaken(String code, Object except) {
        for (int i = 0; i < nTaxType; i++) {
            if (taxTypes[i] != except && taxTypes[i].getTaxCode().equalsIgnoreCase(code)) return true;
        }
        return false;
    }

    public static boolean obligationIdTaken(String id, Object except) {
        for (int i = 0; i < nObligation; i++) {
            if (obligations[i] != except && obligations[i].getObligationId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    public static boolean declarationIdTaken(String id, Object except) {
        for (int i = 0; i < nDeclaration; i++) {
            if (declarations[i] != except && declarations[i].getDeclarationId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    public static boolean assessmentIdTaken(String id, Object except) {
        for (int i = 0; i < nAssessment; i++) {
            if (assessments[i] != except && assessments[i].getAssessmentId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    public static boolean paymentIdTaken(String id) {
        for (int i = 0; i < nPayment; i++) {
            if (payments[i].getPaymentId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    /** Payment references are unique globally (across all assessments). */
    public static boolean paymentReferenceTaken(String ref) {
        for (int i = 0; i < nPayment; i++) {
            if (payments[i].getPaymentReference().equalsIgnoreCase(ref)) return true;
        }
        return false;
    }

    public static boolean penaltyIdTaken(String id) {
        for (int i = 0; i < nPenalty; i++) {
            if (penalties[i].getPenaltyId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    public static boolean refundIdTaken(String id) {
        for (int i = 0; i < nRefund; i++) {
            if (refunds[i].getRefundId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    public static boolean clearanceIdTaken(String id) {
        for (int i = 0; i < nClearance; i++) {
            if (clearances[i].getClearanceId().equalsIgnoreCase(id)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ lookups (null when not found)
    /** Finds a taxpayer by TIN (or by party ID). */
    public static RegisteredTaxpayer findTaxpayer(String key) {
        if (key == null) return null;
        for (int i = 0; i < nIndividual; i++) {
            if (individuals[i].getTin().equals(key)) return individuals[i];
        }
        for (int i = 0; i < nCorporate; i++) {
            if (corporates[i].getTin().equals(key)) return corporates[i];
        }
        for (int i = 0; i < nIndividual; i++) {
            if (individuals[i].getPartyId().equalsIgnoreCase(key)) return individuals[i];
        }
        for (int i = 0; i < nCorporate; i++) {
            if (corporates[i].getPartyId().equalsIgnoreCase(key)) return corporates[i];
        }
        return null;
    }

    /** Finds an officer by staff number (or by party ID). */
    public static RevenueOfficer findOfficer(String key) {
        if (key == null) return null;
        for (int i = 0; i < nOfficer; i++) {
            if (officers[i].getStaffNumber().equalsIgnoreCase(key) || officers[i].getPartyId().equalsIgnoreCase(key)) return officers[i];
        }
        return null;
    }

    /** Finds a tax type by tax code (or by tax type ID). */
    public static TaxType findTaxType(String key) {
        if (key == null) return null;
        for (int i = 0; i < nTaxType; i++) {
            if (taxTypes[i].getTaxCode().equalsIgnoreCase(key) || taxTypes[i].getTaxTypeId().equalsIgnoreCase(key)) return taxTypes[i];
        }
        return null;
    }

    public static TaxObligation findObligation(String id) {
        for (int i = 0; i < nObligation; i++) {
            if (obligations[i].getObligationId().equalsIgnoreCase(id)) return obligations[i];
        }
        return null;
    }

    public static TaxDeclaration findDeclaration(String id) {
        for (int i = 0; i < nDeclaration; i++) {
            if (declarations[i].getDeclarationId().equalsIgnoreCase(id)) return declarations[i];
        }
        return null;
    }

    public static TaxAssessment findAssessment(String id) {
        for (int i = 0; i < nAssessment; i++) {
            if (assessments[i].getAssessmentId().equalsIgnoreCase(id)) return assessments[i];
        }
        return null;
    }

    public static TaxPayment findPayment(String id) {
        for (int i = 0; i < nPayment; i++) {
            if (payments[i].getPaymentId().equalsIgnoreCase(id) || payments[i].getPaymentReference().equalsIgnoreCase(id)) return payments[i];
        }
        return null;
    }

    public static Penalty findPenalty(String id) {
        for (int i = 0; i < nPenalty; i++) {
            if (penalties[i].getPenaltyId().equalsIgnoreCase(id)) return penalties[i];
        }
        return null;
    }

    public static TaxRefund findRefund(String id) {
        for (int i = 0; i < nRefund; i++) {
            if (refunds[i].getRefundId().equalsIgnoreCase(id)) return refunds[i];
        }
        return null;
    }

    public static TaxClearance findClearance(String id) {
        for (int i = 0; i < nClearance; i++) {
            if (clearances[i].getClearanceId().equalsIgnoreCase(id)) return clearances[i];
        }
        return null;
    }

    // ------------------------------------------------------------------ relationships
    /** The one non-rejected declaration of an obligation (or null). */
    public static TaxDeclaration activeDeclaration(TaxObligation o) {
        for (int i = 0; i < nDeclaration; i++) {
            if (declarations[i].getObligation() == o && !TaxDeclaration.REJECTED.equals(declarations[i].getStatus())) return declarations[i];
        }
        return null;
    }

    /** The non-cancelled assessment of a declaration (or null). */
    public static TaxAssessment liveAssessment(TaxDeclaration d) {
        for (int i = 0; i < nAssessment; i++) {
            if (assessments[i].getDeclaration() == d && !TaxAssessment.CANCELLED.equals(assessments[i].getStatus())) return assessments[i];
        }
        return null;
    }

    /** An obligation of the same taxpayer + tax type whose period overlaps [start, end] (or null). */
    public static TaxObligation findOverlap(RegisteredTaxpayer t, TaxType type, LocalDate start, LocalDate end, Object except) {
        for (int i = 0; i < nObligation; i++) {
            TaxObligation o = obligations[i];
            if (o != except && o.getTaxpayer() == t && o.getTaxType() == type
                    && TaxObligation.periodsOverlap(o.getPeriodStart(), o.getPeriodEnd(), start, end)) return o;
        }
        return null;
    }

    public static Penalty findPenaltyFor(TaxObligation o, String type, Object except) {
        for (int i = 0; i < nPenalty; i++) {
            if (penalties[i] != except && penalties[i].getObligation() == o && penalties[i].getPenaltyType().equals(type)) return penalties[i];
        }
        return null;
    }

    public static TaxRefund pendingRefund(TaxAssessment a, Object except) {
        for (int i = 0; i < nRefund; i++) {
            if (refunds[i] != except && refunds[i].getAssessment() == a && TaxRefund.PENDING.equals(refunds[i].getStatus())) return refunds[i];
        }
        return null;
    }

    public static TaxClearance pendingClearance(RegisteredTaxpayer t, Object except) {
        for (int i = 0; i < nClearance; i++) {
            if (clearances[i] != except && clearances[i].getTaxpayer() == t && TaxClearance.PENDING.equals(clearances[i].getStatus())) return clearances[i];
        }
        return null;
    }

    public static boolean taxTypeInUse(TaxType type) {
        for (int i = 0; i < nObligation; i++) {
            if (obligations[i].getTaxType() == type && activeDeclaration(obligations[i]) != null) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ money
    public static BigDecimal penaltiesTotal(TaxObligation o) {
        BigDecimal sum = BigDecimal.ZERO.setScale(2);
        for (int i = 0; i < nPenalty; i++) {
            if (penalties[i].getObligation() == o) sum = sum.add(penalties[i].getPenaltyAmount());
        }
        return sum;
    }

    public static BigDecimal paymentsTotal(TaxAssessment a) {
        BigDecimal sum = BigDecimal.ZERO.setScale(2);
        for (int i = 0; i < nPayment; i++) {
            if (payments[i].getAssessment() == a) sum = sum.add(payments[i].getAmount());
        }
        return sum;
    }

    public static BigDecimal approvedRefundsTotal(TaxAssessment a) {
        BigDecimal sum = BigDecimal.ZERO.setScale(2);
        for (int i = 0; i < nRefund; i++) {
            if (refunds[i].getAssessment() == a && TaxRefund.APPROVED.equals(refunds[i].getStatus())) sum = sum.add(refunds[i].getRequestedAmount());
        }
        return sum;
    }

    /**
     * Balance = assessment total + applicable penalties - confirmed payments
     * (+ refunds already paid back). A negative balance means an overpayment.
     */
    public static BigDecimal balance(TaxAssessment a) {
        return a.getTotalAssessed()
                .add(penaltiesTotal(a.getDeclaration().getObligation()))
                .subtract(paymentsTotal(a))
                .add(approvedRefundsTotal(a));
    }

    /** What can still be paid (never negative). */
    public static BigDecimal outstanding(TaxAssessment a) {
        BigDecimal b = balance(a);
        return b.signum() > 0 ? b : BigDecimal.ZERO.setScale(2);
    }

    /** Verified overpayment still available for refund (never negative). */
    public static BigDecimal overpayment(TaxAssessment a) {
        BigDecimal b = balance(a);
        return b.signum() < 0 ? b.negate() : BigDecimal.ZERO.setScale(2);
    }

    // ------------------------------------------------------------------ clearance rules
    /**
     * Reasons why a tax clearance cannot be APPROVED for this taxpayer.
     * Empty text means the taxpayer is eligible.
     */
    public static String clearanceBlockers(RegisteredTaxpayer t) {
        StringBuilder sb = new StringBuilder();
        LocalDate today = LocalDate.now();
        if (!t.isActive()) {
            sb.append("  - taxpayer status is ").append(t.getTaxpayerStatus()).append(" (must be ACTIVE)\n");
        }
        for (int i = 0; i < nObligation; i++) {
            TaxObligation o = obligations[i];
            if (o.getTaxpayer() != t) continue;
            TaxDeclaration d = activeDeclaration(o);
            if (d == null) {
                if (o.isOverdue(today)) {
                    sb.append("  - obligation ").append(o.getObligationId()).append(" is overdue (due ").append(o.getDueDate())
                            .append(") and has no active declaration\n");
                }
                continue;
            }
            TaxAssessment a = liveAssessment(d);
            if (a == null || !TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                sb.append("  - declaration ").append(d.getDeclarationId()).append(" is unresolved (")
                        .append(a == null ? "not assessed yet" : "assessment " + a.getAssessmentId() + " is " + a.getStatus())
                        .append(")\n");
                continue;
            }
            BigDecimal due = outstanding(a);
            if (o.isOverdue(today) && due.signum() > 0) {
                sb.append("  - obligation ").append(o.getObligationId()).append(" is overdue and unpaid: balance ")
                        .append(due.toPlainString()).append(" on assessment ").append(a.getAssessmentId()).append("\n");
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------------------ whole-store views (arrays only)
    public static TaxParty[] allParties() {
        TaxParty[] all = new TaxParty[nIndividual + nCorporate + nOfficer];
        int k = 0;
        for (int i = 0; i < nIndividual; i++) all[k++] = individuals[i];
        for (int i = 0; i < nCorporate; i++) all[k++] = corporates[i];
        for (int i = 0; i < nOfficer; i++) all[k++] = officers[i];
        return all;
    }

    /** Every stored record, as the common Identifiable type. */
    public static Identifiable[] allRecords() {
        int total = nIndividual + nCorporate + nOfficer + nTaxType + nObligation + nDeclaration + nAssessment
                + nPayment + nPenalty + nRefund + nClearance;
        Identifiable[] all = new Identifiable[total];
        int k = 0;
        for (int i = 0; i < nIndividual; i++) all[k++] = individuals[i];
        for (int i = 0; i < nCorporate; i++) all[k++] = corporates[i];
        for (int i = 0; i < nOfficer; i++) all[k++] = officers[i];
        for (int i = 0; i < nTaxType; i++) all[k++] = taxTypes[i];
        for (int i = 0; i < nObligation; i++) all[k++] = obligations[i];
        for (int i = 0; i < nDeclaration; i++) all[k++] = declarations[i];
        for (int i = 0; i < nAssessment; i++) all[k++] = assessments[i];
        for (int i = 0; i < nPayment; i++) all[k++] = payments[i];
        for (int i = 0; i < nPenalty; i++) all[k++] = penalties[i];
        for (int i = 0; i < nRefund; i++) all[k++] = refunds[i];
        for (int i = 0; i < nClearance; i++) all[k++] = clearances[i];
        return all;
    }

    /** True when the record's ID, or one of its alternative keys (TIN, national ID, ...), equals the key. */
    private static boolean matches(Identifiable x, String key) {
        if (x.getId().equalsIgnoreCase(key)) return true;
        if (x instanceof RegisteredTaxpayer && ((RegisteredTaxpayer) x).getTin().equals(key)) return true;
        if (x instanceof IndividualTaxpayer && ((IndividualTaxpayer) x).getNationalId().equals(key)) return true;
        if (x instanceof CorporateTaxpayer && ((CorporateTaxpayer) x).getCompanyRegistrationNo().equalsIgnoreCase(key)) return true;
        if (x instanceof RevenueOfficer && ((RevenueOfficer) x).getStaffNumber().equalsIgnoreCase(key)) return true;
        if (x instanceof TaxType && ((TaxType) x).getTaxCode().equalsIgnoreCase(key)) return true;
        if (x instanceof TaxPayment && ((TaxPayment) x).getPaymentReference().equalsIgnoreCase(key)) return true;
        return false;
    }

    /** Search all records by ID / TIN / national ID / company no / staff no / tax code / payment reference. */
    public static Identifiable[] search(String key) {
        Identifiable[] all = allRecords();
        int hits = 0;
        for (int i = 0; i < all.length; i++) {
            if (matches(all[i], key)) hits++;
        }
        Identifiable[] found = new Identifiable[hits];
        int k = 0;
        for (int i = 0; i < all.length; i++) {
            if (matches(all[i], key)) found[k++] = all[i];
        }
        return found;
    }
}
