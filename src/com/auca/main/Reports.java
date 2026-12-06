package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.abstracts.TaxParty;
import com.auca.exceptions.RecordNotFoundException;
import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.penalty.Penalty;
import com.auca.taxassessment.TaxAssessment;
import com.auca.taxclearance.TaxClearance;
import com.auca.taxdeclaration.TaxDeclaration;
import com.auca.taxobligation.TaxObligation;
import com.auca.taxpayment.TaxPayment;
import com.auca.taxrefund.TaxRefund;
import java.math.BigDecimal;

/** Read-only views: all records, histories, search, statement, balances, reports, polymorphism demo. */
final class Reports {
    private Reports() {
    }

    private static String m(BigDecimal v) {
        return v.toPlainString();
    }

    private static void section(String title, int count, int cap) {
        System.out.println();
        System.out.println("== " + title + " (" + count + " of " + cap + ") ==");
        if (count == 0) {
            System.out.println("  (none)");
        }
    }

    private static void show(Validatable v, boolean full) {
        if (full) {
            v.printDetails();
            System.out.println();
        } else {
            System.out.println("  " + v.getSummary());
        }
    }

    // ------------------------------------------------------------------ 9
    static void viewAll() {
        String c = Input.ask("  Detail level  [1] one summary line per record   [2] full details : ");
        boolean full;
        if (c.equals("1")) {
            full = false;
        } else if (c.equals("2")) {
            full = true;
        } else {
            System.out.println("  Unknown choice '" + c + "' - showing summary lines.");
            full = false;
        }
        section("INDIVIDUAL TAXPAYERS", Store.individualCount(), Store.CAP_INDIVIDUAL);
        for (int i = 0; i < Store.individualCount(); i++) show(Store.individuals()[i], full);
        section("CORPORATE TAXPAYERS", Store.corporateCount(), Store.CAP_CORPORATE);
        for (int i = 0; i < Store.corporateCount(); i++) show(Store.corporates()[i], full);
        section("REVENUE OFFICERS", Store.officerCount(), Store.CAP_OFFICER);
        for (int i = 0; i < Store.officerCount(); i++) show(Store.officers()[i], full);
        section("TAX TYPES", Store.taxTypeCount(), Store.CAP_TAXTYPE);
        for (int i = 0; i < Store.taxTypeCount(); i++) show(Store.taxTypes()[i], full);
        section("TAX OBLIGATIONS", Store.obligationCount(), Store.CAP_OBLIGATION);
        for (int i = 0; i < Store.obligationCount(); i++) show(Store.obligations()[i], full);
        section("TAX DECLARATIONS", Store.declarationCount(), Store.CAP_DECLARATION);
        for (int i = 0; i < Store.declarationCount(); i++) show(Store.declarations()[i], full);
        section("TAX ASSESSMENTS", Store.assessmentCount(), Store.CAP_ASSESSMENT);
        for (int i = 0; i < Store.assessmentCount(); i++) show(Store.assessments()[i], full);
        section("TAX PAYMENTS", Store.paymentCount(), Store.CAP_PAYMENT);
        for (int i = 0; i < Store.paymentCount(); i++) show(Store.payments()[i], full);
        section("PENALTIES", Store.penaltyCount(), Store.CAP_PENALTY);
        for (int i = 0; i < Store.penaltyCount(); i++) show(Store.penalties()[i], full);
        section("TAX REFUNDS", Store.refundCount(), Store.CAP_REFUND);
        for (int i = 0; i < Store.refundCount(); i++) show(Store.refunds()[i], full);
        section("TAX CLEARANCES", Store.clearanceCount(), Store.CAP_CLEARANCE);
        for (int i = 0; i < Store.clearanceCount(); i++) show(Store.clearances()[i], full);
    }

    // ------------------------------------------------------------------ 10 / 11
    /** Returns null for ALL, or the taxpayer; throws when the TIN is unknown. */
    private static RegisteredTaxpayer askTaxpayerFilter() throws Exception {
        String key = Input.ask("  Taxpayer TIN (or ALL) : ");
        if (key.isEmpty()) throw new ValidationException("TIN is required (type ALL to see everything).");
        if (key.equalsIgnoreCase("ALL")) return null;
        RegisteredTaxpayer t = Store.findTaxpayer(key);
        if (t == null) throw new RecordNotFoundException("No taxpayer with TIN '" + key + "'.");
        return t;
    }

    static void declarationHistory() throws Exception {
        RegisteredTaxpayer t = askTaxpayerFilter();
        System.out.println();
        System.out.println("== DECLARATION HISTORY" + (t == null ? " (all taxpayers)" : " for " + t.getDisplayName()) + " ==");
        int shown = 0;
        for (int i = 0; i < Store.declarationCount(); i++) {
            TaxDeclaration d = Store.declarations()[i];
            if (t != null && d.getObligation().getTaxpayer() != t) continue;
            TaxAssessment a = Store.liveAssessment(d);
            System.out.println("  " + d.getDeclarationId() + " | TIN " + d.getObligation().getTaxpayer().getTin() + " | "
                    + d.getObligation().getTaxType().getTaxCode() + " " + d.getObligation().getPeriodStart() + ".." + d.getObligation().getPeriodEnd()
                    + " | due " + d.getObligation().getDueDate() + " | filed " + d.getFilingDate() + (d.isFiledLate() ? " (LATE)" : "")
                    + " | taxable " + m(d.getTaxableAmount()) + " | tax " + m(d.getDeclaredTax()) + " | " + d.getStatus()
                    + " | assessment " + (a == null ? "-" : a.getAssessmentId() + " " + a.getStatus()));
            shown++;
        }
        System.out.println(shown == 0 ? "  (no declarations)" : "  " + shown + " declaration(s).");
    }

    static void assessmentHistory() throws Exception {
        RegisteredTaxpayer t = askTaxpayerFilter();
        System.out.println();
        System.out.println("== ASSESSMENT HISTORY" + (t == null ? " (all taxpayers)" : " for " + t.getDisplayName()) + " ==");
        int shown = 0;
        for (int i = 0; i < Store.assessmentCount(); i++) {
            TaxAssessment a = Store.assessments()[i];
            if (t != null && a.getDeclaration().getObligation().getTaxpayer() != t) continue;
            System.out.println("  " + a.getAssessmentId() + " | declaration " + a.getDeclaration().getDeclarationId() + " | TIN "
                    + a.getDeclaration().getObligation().getTaxpayer().getTin() + " | tax " + m(a.getAssessedTax()) + " + adj " + m(a.getAdjustmentAmount())
                    + " = " + m(a.getTotalAssessed()) + " | " + a.getAssessmentDate() + " | " + a.getStatus()
                    + (TaxAssessment.CONFIRMED.equals(a.getStatus())
                    ? " | paid " + m(Store.paymentsTotal(a)) + " | balance " + m(Store.balance(a)) : ""));
            shown++;
        }
        System.out.println(shown == 0 ? "  (no assessments)" : "  " + shown + " assessment(s).");
    }

    // ------------------------------------------------------------------ 16
    static void search() throws Exception {
        String key = Input.ask("  Enter an ID, TIN, national ID, company no., staff no., tax code or payment reference : ");
        if (key.isEmpty()) throw new ValidationException("Search key is required.");
        Identifiable[] found = Store.search(key);
        if (found.length == 0) throw new RecordNotFoundException("No record matches '" + key + "'.");
        System.out.println("  " + found.length + " record(s) found:");
        for (int i = 0; i < found.length; i++) {
            System.out.println();
            ((Validatable) found[i]).printDetails();
        }
    }

    // ------------------------------------------------------------------ 18
    static void statement() throws Exception {
        String key = Input.ask("  Taxpayer TIN : ");
        if (key.isEmpty()) throw new ValidationException("TIN is required.");
        RegisteredTaxpayer t = Store.findTaxpayer(key);
        if (t == null) throw new RecordNotFoundException("No taxpayer with TIN '" + key + "'.");
        System.out.println();
        System.out.println("================ TAXPAYER STATEMENT ================");
        t.printDetails();
        BigDecimal assessed = BigDecimal.ZERO.setScale(2);
        BigDecimal penalties = BigDecimal.ZERO.setScale(2);
        BigDecimal paid = BigDecimal.ZERO.setScale(2);
        BigDecimal refunded = BigDecimal.ZERO.setScale(2);
        BigDecimal due = BigDecimal.ZERO.setScale(2);
        int count = 0;
        for (int i = 0; i < Store.obligationCount(); i++) {
            TaxObligation o = Store.obligations()[i];
            if (o.getTaxpayer() != t) continue;
            count++;
            System.out.println();
            System.out.println("  " + o.getSummary());
            TaxDeclaration d = Store.activeDeclaration(o);
            if (d == null) {
                System.out.println("    no active declaration" + (o.isOverdue(java.time.LocalDate.now()) ? " - OVERDUE" : ""));
            } else {
                System.out.println("    " + d.getSummary());
                TaxAssessment a = Store.liveAssessment(d);
                if (a == null) {
                    System.out.println("    not assessed yet");
                } else {
                    System.out.println("    " + a.getSummary());
                    for (int k = 0; k < Store.paymentCount(); k++) {
                        TaxPayment p = Store.payments()[k];
                        if (p.getAssessment() == a) System.out.println("      " + p.getSummary());
                    }
                    for (int k = 0; k < Store.refundCount(); k++) {
                        TaxRefund r = Store.refunds()[k];
                        if (r.getAssessment() == a) System.out.println("      " + r.getSummary());
                    }
                    if (TaxAssessment.CONFIRMED.equals(a.getStatus())) {
                        assessed = assessed.add(a.getTotalAssessed());
                        paid = paid.add(Store.paymentsTotal(a));
                        refunded = refunded.add(Store.approvedRefundsTotal(a));
                        due = due.add(Store.outstanding(a));
                    }
                }
            }
            for (int k = 0; k < Store.penaltyCount(); k++) {
                Penalty p = Store.penalties()[k];
                if (p.getObligation() == o) {
                    System.out.println("    " + p.getSummary());
                    penalties = penalties.add(p.getPenaltyAmount());
                }
            }
        }
        if (count == 0) System.out.println("\n  (no obligations for this taxpayer)");
        System.out.println();
        System.out.println("  TOTALS (confirmed assessments): assessed " + m(assessed) + " | penalties on this taxpayer " + m(penalties)
                + " | paid " + m(paid) + " | refunded " + m(refunded) + " | OUTSTANDING " + m(due));
        System.out.println("  Clearances:");
        boolean any = false;
        for (int k = 0; k < Store.clearanceCount(); k++) {
            TaxClearance c = Store.clearances()[k];
            if (c.getTaxpayer() == t) {
                System.out.println("    " + c.getSummary());
                any = true;
            }
        }
        if (!any) System.out.println("    (none)");
    }

    // ------------------------------------------------------------------ 19
    static void outstanding() {
        System.out.println();
        System.out.println("== OUTSTANDING BALANCES (confirmed assessments) ==");
        System.out.println("  balance = assessment total + applicable penalties - confirmed payments (+ refunds paid back)");
        BigDecimal grand = BigDecimal.ZERO.setScale(2);
        int owing = 0;
        int over = 0;
        for (int i = 0; i < Store.assessmentCount(); i++) {
            TaxAssessment a = Store.assessments()[i];
            if (!TaxAssessment.CONFIRMED.equals(a.getStatus())) continue;
            BigDecimal bal = Store.balance(a);
            TaxObligation o = a.getDeclaration().getObligation();
            String line = "  " + a.getAssessmentId() + " | TIN " + o.getTaxpayer().getTin() + " | " + o.getTaxpayer().getDisplayName()
                    + " | total " + m(a.getTotalAssessed()) + " + penalties " + m(Store.penaltiesTotal(o)) + " - paid " + m(Store.paymentsTotal(a))
                    + " + refunded " + m(Store.approvedRefundsTotal(a)) + " = " + m(bal);
            if (bal.signum() > 0) {
                System.out.println(line + "  OWES" + (o.isOverdue(java.time.LocalDate.now()) ? " (OVERDUE)" : ""));
                grand = grand.add(bal);
                owing++;
            } else if (bal.signum() < 0) {
                System.out.println(line + "  OVERPAID");
                over++;
            }
        }
        if (owing == 0 && over == 0) System.out.println("  (no outstanding balances)");
        System.out.println("  Assessments owing: " + owing + " | overpaid: " + over + " | TOTAL OUTSTANDING: " + m(grand));
    }

    // ------------------------------------------------------------------ 20
    static void taxReports() {
        System.out.println();
        System.out.println("================ TAX REPORTS ================");
        System.out.println("-- Records stored --");
        System.out.println("  Individual taxpayers : " + Store.individualCount() + "/" + Store.CAP_INDIVIDUAL);
        System.out.println("  Corporate taxpayers  : " + Store.corporateCount() + "/" + Store.CAP_CORPORATE);
        System.out.println("  Revenue officers     : " + Store.officerCount() + "/" + Store.CAP_OFFICER);
        System.out.println("  Tax types            : " + Store.taxTypeCount() + "/" + Store.CAP_TAXTYPE);
        System.out.println("  Obligations          : " + Store.obligationCount() + "/" + Store.CAP_OBLIGATION);
        System.out.println("  Declarations         : " + Store.declarationCount() + "/" + Store.CAP_DECLARATION);
        System.out.println("  Assessments          : " + Store.assessmentCount() + "/" + Store.CAP_ASSESSMENT);
        System.out.println("  Payments             : " + Store.paymentCount() + "/" + Store.CAP_PAYMENT);
        System.out.println("  Penalties            : " + Store.penaltyCount() + "/" + Store.CAP_PENALTY);
        System.out.println("  Refunds              : " + Store.refundCount() + "/" + Store.CAP_REFUND);
        System.out.println("  Clearances           : " + Store.clearanceCount() + "/" + Store.CAP_CLEARANCE);

        int filed = 0, late = 0, rejected = 0, assessedDecl = 0;
        BigDecimal declaredTax = BigDecimal.ZERO.setScale(2);
        for (int i = 0; i < Store.declarationCount(); i++) {
            TaxDeclaration d = Store.declarations()[i];
            if (TaxDeclaration.FILED.equals(d.getStatus())) filed++;
            else if (TaxDeclaration.LATE.equals(d.getStatus())) late++;
            else if (TaxDeclaration.REJECTED.equals(d.getStatus())) rejected++;
            else assessedDecl++;
            if (d.isActive()) declaredTax = declaredTax.add(d.getDeclaredTax());
        }
        System.out.println("-- Declarations -- FILED " + filed + " | LATE " + late + " | ASSESSED " + assessedDecl + " | REJECTED " + rejected
                + " | total declared tax (not rejected) " + m(declaredTax));

        int draft = 0, confirmed = 0, cancelled = 0;
        BigDecimal confirmedTotal = BigDecimal.ZERO.setScale(2);
        BigDecimal outstanding = BigDecimal.ZERO.setScale(2);
        for (int i = 0; i < Store.assessmentCount(); i++) {
            TaxAssessment a = Store.assessments()[i];
            if (TaxAssessment.DRAFT.equals(a.getStatus())) draft++;
            else if (TaxAssessment.CANCELLED.equals(a.getStatus())) cancelled++;
            else {
                confirmed++;
                confirmedTotal = confirmedTotal.add(a.getTotalAssessed());
                outstanding = outstanding.add(Store.outstanding(a));
            }
        }
        System.out.println("-- Assessments -- DRAFT " + draft + " | CONFIRMED " + confirmed + " | CANCELLED " + cancelled
                + " | confirmed total " + m(confirmedTotal) + " | outstanding " + m(outstanding));

        BigDecimal pay = BigDecimal.ZERO.setScale(2);
        for (int i = 0; i < Store.paymentCount(); i++) pay = pay.add(Store.payments()[i].getAmount());
        BigDecimal pen = BigDecimal.ZERO.setScale(2);
        for (int i = 0; i < Store.penaltyCount(); i++) pen = pen.add(Store.penalties()[i].getPenaltyAmount());
        System.out.println("-- Money -- payments received " + m(pay) + " | penalties charged " + m(pen));

        int rp = 0, ra = 0, rr = 0;
        BigDecimal refunded = BigDecimal.ZERO.setScale(2);
        for (int i = 0; i < Store.refundCount(); i++) {
            TaxRefund r = Store.refunds()[i];
            if (TaxRefund.PENDING.equals(r.getStatus())) rp++;
            else if (TaxRefund.APPROVED.equals(r.getStatus())) {
                ra++;
                refunded = refunded.add(r.getRequestedAmount());
            } else rr++;
        }
        System.out.println("-- Refunds -- PENDING " + rp + " | APPROVED " + ra + " (" + m(refunded) + ") | REJECTED " + rr);

        int cp = 0, ca = 0, cr = 0;
        for (int i = 0; i < Store.clearanceCount(); i++) {
            TaxClearance c = Store.clearances()[i];
            if (TaxClearance.PENDING.equals(c.getStatus())) cp++;
            else if (TaxClearance.APPROVED.equals(c.getStatus())) ca++;
            else cr++;
        }
        System.out.println("-- Clearances -- PENDING " + cp + " | APPROVED " + ca + " | REJECTED " + cr);

        int act = 0, inact = 0;
        for (int i = 0; i < Store.individualCount(); i++) if (Store.individuals()[i].isActive()) act++; else inact++;
        for (int i = 0; i < Store.corporateCount(); i++) if (Store.corporates()[i].isActive()) act++; else inact++;
        System.out.println("-- Taxpayers -- ACTIVE " + act + " | not active " + inact);
    }

    // ------------------------------------------------------------------ 21
    static void polymorphism() {
        System.out.println();
        System.out.println("================ RUNTIME POLYMORPHISM ================");
        System.out.println("TaxParty and RegisteredTaxpayer are abstract: 'new TaxParty(...)' or 'new RegisteredTaxpayer(...)' does not compile.");
        TaxParty[] parties = Store.allParties();
        Identifiable[] records = Store.allRecords();
        if (records.length == 0) {
            System.out.println("No records yet - register some taxpayers, officers and tax types first.");
            return;
        }
        System.out.println();
        System.out.println("1) TaxParty[] (" + parties.length + " objects of different concrete types) - the overriding method that runs is chosen at runtime:");
        for (int i = 0; i < parties.length; i++) {
            TaxParty p = parties[i];
            System.out.println("  [" + i + "] " + p.getClass().getSimpleName() + " | getDisplayName() = " + p.getDisplayName()
                    + " | getRoleDescription() = " + p.getRoleDescription() + " | isActive() = " + p.isActive());
            System.out.println("       getSummary() = " + p.getSummary());
            if (p instanceof RegisteredTaxpayer) {
                RegisteredTaxpayer r = (RegisteredTaxpayer) p;
                System.out.println("       RegisteredTaxpayer view: category " + r.getTaxpayerCategory() + ", turnover " + m(r.getAnnualTurnover()));
            }
        }
        System.out.println();
        System.out.println("2) Identifiable[] (" + records.length + " objects: people AND business records share one interface type):");
        for (int i = 0; i < records.length; i++) {
            Identifiable x = records[i];
            System.out.println("  [" + i + "] " + x.getClass().getSimpleName() + " | id " + x.getId() + " | " + x.getDisplayName() + " | active " + x.isActive());
        }
        System.out.println();
        System.out.println("3) Validatable view of the same objects - validate() / getSummary() dispatched dynamically:");
        for (int i = 0; i < records.length; i++) {
            Validatable v = (Validatable) records[i];
            String result;
            try {
                v.validate();
                result = "valid";
            } catch (ValidationException e) {
                result = "INVALID (" + e.getClass().getSimpleName() + ": " + e.getMessage() + ")";
            }
            System.out.println("  [" + i + "] " + v.getSummary() + "  ->  " + result);
        }
    }
}
