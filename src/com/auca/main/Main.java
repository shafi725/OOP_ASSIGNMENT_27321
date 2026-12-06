package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.corporatetaxpayer.CorporateTaxpayer;
import com.auca.exceptions.RecordNotFoundException;
import com.auca.exceptions.ValidationException;
import com.auca.individualtaxpayer.IndividualTaxpayer;
import com.auca.penalty.Penalty;
import com.auca.revenueofficer.RevenueOfficer;
import com.auca.taxassessment.TaxAssessment;
import com.auca.taxclearance.TaxClearance;
import com.auca.taxdeclaration.TaxDeclaration;
import com.auca.taxobligation.TaxObligation;
import com.auca.taxrefund.TaxRefund;
import com.auca.taxtype.TaxType;

/**
 * Tax Administration Management System (TAMS) - console application.
 * Teaching simulation only: all rates, deadlines and amounts are fictional.
 */
public class Main {
    private static final String[] LEFT = {
        "Register Individual Taxpayer", "Register Corporate Taxpayer", "Register Revenue Officer", "Register Tax Type",
        "Create Tax Obligation", "File Tax Declaration", "Assess Declaration", "Confirm Assessment", "View All Records",
        "View Declaration History", "View Assessment History"};
    private static final String[] RIGHT = {
        "Record Tax Payment", "Calculate / Record Penalty", "Request / Approve Refund", "Request / Issue Tax Clearance",
        "Search Record by ID / TIN", "Update Eligible Record", "View Taxpayer Statement", "View Outstanding Balances",
        "View Tax Reports", "Demonstrate Polymorphism", "Exit"};

    public static void main(String[] args) {
        System.out.println("Teaching simulation - all rates, deadlines and amounts are illustrative, not official tax law.");
        boolean running = true;
        while (running) {
            printMenu();
            String choice = Input.ask("Select option: ");
            int option;
            try {
                option = Integer.parseInt(choice);
            } catch (NumberFormatException e) {
                System.out.println("  Unknown option '" + choice + "'. Please type a number from 0 to 21.");
                continue;
            }
            if (option == 0) {
                running = false;
                continue;
            }
            try {
                dispatch(option);
            } catch (Exception e) {
                String msg = e.getMessage();
                System.out.println("  [!] " + e.getClass().getSimpleName() + ": " + (msg == null ? "the operation could not be completed" : msg));
                System.out.println("  Nothing was changed.");
            }
        }
        System.out.println("Goodbye.");
    }

    private static void printMenu() {
        System.out.println();
        System.out.println("================ TAX ADMINISTRATION MANAGEMENT ================");
        for (int i = 0; i < LEFT.length; i++) {
            String right = i < 10 ? String.format("%2d %s", i + 12, RIGHT[i]) : String.format("%2d %s", 0, RIGHT[10]);
            System.out.println(String.format("%2d %-32s %s", i + 1, LEFT[i], right));
        }
    }

    private static void dispatch(int option) throws Exception {
        switch (option) {
            case 1:
                new PartyForms.IndividualForm(null).run();
                break;
            case 2:
                new PartyForms.CorporateForm(null).run();
                break;
            case 3:
                new PartyForms.OfficerForm(null).run();
                break;
            case 4:
                new TaxForms.TaxTypeForm(null).run();
                break;
            case 5:
                new TaxForms.ObligationForm(null).run();
                break;
            case 6:
                new TaxForms.DeclarationForm((TaxDeclaration) null).run();
                break;
            case 7:
                new TaxForms.AssessmentForm(null).run();
                break;
            case 8:
                new TaxForms.ConfirmAssessmentForm().run();
                break;
            case 9:
                Reports.viewAll();
                break;
            case 10:
                Reports.declarationHistory();
                break;
            case 11:
                Reports.assessmentHistory();
                break;
            case 12:
                new MoneyForms.PaymentForm().run();
                break;
            case 13:
                new MoneyForms.PenaltyForm(null).run();
                break;
            case 14:
                refundMenu();
                break;
            case 15:
                clearanceMenu();
                break;
            case 16:
                Reports.search();
                break;
            case 17:
                updateRecord();
                break;
            case 18:
                Reports.statement();
                break;
            case 19:
                Reports.outstanding();
                break;
            case 20:
                Reports.taxReports();
                break;
            case 21:
                Reports.polymorphism();
                break;
            default:
                System.out.println("  Unknown option " + option + ". Please type a number from 0 to 21.");
        }
    }

    private static void refundMenu() {
        String c = Input.ask("  [1] Request a refund   [2] Approve / reject a pending refund   [0] Back : ");
        if (c.equals("1")) {
            new MoneyForms.RefundForm(null).run();
        } else if (c.equals("2")) {
            new MoneyForms.RefundDecisionForm().run();
        } else if (!c.equals("0")) {
            System.out.println("  Unknown choice '" + c + "'.");
        }
    }

    private static void clearanceMenu() {
        String c = Input.ask("  [1] Request a tax clearance   [2] Issue / reject a pending clearance   [0] Back : ");
        if (c.equals("1")) {
            new MoneyForms.ClearanceForm(null).run();
        } else if (c.equals("2")) {
            new MoneyForms.ClearanceDecisionForm().run();
        } else if (!c.equals("0")) {
            System.out.println("  Unknown choice '" + c + "'.");
        }
    }

    private static String askKey(String what) throws Exception {
        String key = Input.ask("  Enter the " + what + " of the record to update : ");
        if (key.isEmpty()) throw new ValidationException("The " + what + " is required.");
        return key;
    }

    private static void updateRecord() throws Exception {
        System.out.println("  Update which record?");
        System.out.println("   1 Individual taxpayer     2 Corporate taxpayer     3 Revenue officer     4 Tax type");
        System.out.println("   5 Tax obligation          6 Tax declaration       7 Tax assessment      8 Penalty");
        System.out.println("   9 Pending refund         10 Pending clearance    11 Tax payment         0 Back");
        String c = Input.ask("  Select record type : ");
        switch (c) {
            case "0":
                return;
            case "1": {
                RegisteredTaxpayer t = Store.findTaxpayer(askKey("TIN"));
                if (t == null) throw new RecordNotFoundException("No taxpayer with that TIN.");
                if (!(t instanceof IndividualTaxpayer)) throw new ValidationException("That TIN belongs to a corporate taxpayer - choose type 2.");
                new PartyForms.IndividualForm((IndividualTaxpayer) t).run();
                break;
            }
            case "2": {
                RegisteredTaxpayer t = Store.findTaxpayer(askKey("TIN"));
                if (t == null) throw new RecordNotFoundException("No taxpayer with that TIN.");
                if (!(t instanceof CorporateTaxpayer)) throw new ValidationException("That TIN belongs to an individual taxpayer - choose type 1.");
                new PartyForms.CorporateForm((CorporateTaxpayer) t).run();
                break;
            }
            case "3": {
                RevenueOfficer o = Store.findOfficer(askKey("staff number"));
                if (o == null) throw new RecordNotFoundException("No officer with that staff number.");
                new PartyForms.OfficerForm(o).run();
                break;
            }
            case "4": {
                TaxType t = Store.findTaxType(askKey("tax code"));
                if (t == null) throw new RecordNotFoundException("No tax type with that code.");
                new TaxForms.TaxTypeForm(t).run();
                break;
            }
            case "5": {
                TaxObligation o = Store.findObligation(askKey("obligation ID"));
                if (o == null) throw new RecordNotFoundException("No obligation with that ID.");
                new TaxForms.ObligationForm(o).run();
                break;
            }
            case "6": {
                TaxDeclaration d = Store.findDeclaration(askKey("declaration ID"));
                if (d == null) throw new RecordNotFoundException("No declaration with that ID.");
                new TaxForms.DeclarationForm(d).run();
                break;
            }
            case "7": {
                TaxAssessment a = Store.findAssessment(askKey("assessment ID"));
                if (a == null) throw new RecordNotFoundException("No assessment with that ID.");
                new TaxForms.AssessmentForm(a).run();
                break;
            }
            case "8": {
                Penalty p = Store.findPenalty(askKey("penalty ID"));
                if (p == null) throw new RecordNotFoundException("No penalty with that ID.");
                new MoneyForms.PenaltyForm(p).run();
                break;
            }
            case "9": {
                TaxRefund r = Store.findRefund(askKey("refund ID"));
                if (r == null) throw new RecordNotFoundException("No refund with that ID.");
                new MoneyForms.RefundForm(r).run();
                break;
            }
            case "10": {
                TaxClearance k = Store.findClearance(askKey("clearance ID"));
                if (k == null) throw new RecordNotFoundException("No clearance with that ID.");
                new MoneyForms.ClearanceForm(k).run();
                break;
            }
            case "11":
                System.out.println("  Payments are permanent ledger entries and are not eligible for update.");
                System.out.println("  (A wrong payment is handled with an adjustment on the assessment and, if overpaid, a refund.)");
                break;
            default:
                System.out.println("  Unknown record type '" + c + "'.");
        }
    }
}
