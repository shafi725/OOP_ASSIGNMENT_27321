package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.DuplicateRecordException;
import com.auca.exceptions.InvalidStatusTransitionException;
import com.auca.exceptions.InvalidTaxCalculationException;
import com.auca.exceptions.InvalidTaxPeriodException;
import com.auca.exceptions.PrerequisiteMissingException;
import com.auca.exceptions.RecordNotFoundException;
import com.auca.exceptions.ValidationException;
import com.auca.taxassessment.TaxAssessment;
import com.auca.taxdeclaration.TaxDeclaration;
import com.auca.taxobligation.TaxObligation;
import com.auca.taxtype.TaxType;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/** Forms for the tax set-up and assessment chain: tax type, obligation, declaration, assessment, confirmation. */
final class TaxForms {
    private TaxForms() {
    }

    // ================================================================== TAX TYPE
    static final class TaxTypeForm extends Form {
        private final TaxType existing;

        TaxTypeForm(TaxType existing) {
            super(existing == null ? "REGISTER TAX TYPE" : "UPDATE TAX TYPE",
                    new String[]{"IDENTIFICATION", "TAX DETAILS", "STATUS AND VALIDATION"},
                    new String[][]{
                        {"Tax type ID", "String", "unique, 3-30, A-Z 0-9 - _", "1"},
                        {"Tax code", "String", "unique, 2-10, A-Z 0-9 - _", "1"},
                        {"Tax name", "String", "2-60", "2"},
                        {"Rate (%)", "BigDecimal", "0-100 inclusive, 2 dp", "2"},
                        {"Filing frequency", "String", "MONTHLY/QUARTERLY/ANNUAL", "2"},
                        {"Active", "boolean", "YES/NO", "3"}});
            this.existing = existing;
            if (existing != null) {
                val[0] = existing.getTaxTypeId();
                val[1] = existing.getTaxCode();
                val[2] = existing.getTaxName();
                val[3] = existing.getRate().toPlainString();
                val[4] = existing.getFilingFrequency();
                val[5] = yn(existing.isActive());
                lock(0, 1);
                if (Store.taxTypeInUse(existing)) {
                    lock(3);
                }
            }
        }

        @Override
        protected void beforeStart() throws Exception {
            if (existing == null) {
                Store.ensureRoom("tax types", Store.taxTypeCount(), Store.CAP_TAXTYPE);
            }
        }

        @Override
        protected void onEnter(int s) {
            if (s == 2 && existing != null && locked[3]) {
                System.out.println("  Note: the rate is locked because active declarations already use this tax type.");
            }
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String v = Validators.id("Tax type ID", raw, 3, 30);
                    if (Store.taxTypeIdTaken(v, existing)) throw new DuplicateRecordException("Tax type ID " + v + " already exists.");
                    return v;
                }
                case 1: {
                    String v = Validators.id("Tax code", raw, 2, 10);
                    if (Store.taxCodeTaken(v, existing)) throw new DuplicateRecordException("Tax code " + v + " already exists.");
                    return v;
                }
                case 2:
                    return Validators.text("Tax name", raw, 2, 60);
                case 3:
                    return Validators.parseRate("Tax rate", raw).toPlainString();
                case 4:
                    return Validators.choice("Filing frequency", raw, "MONTHLY", "QUARTERLY", "ANNUAL");
                default:
                    return yn(Validators.yesNo("Active", raw));
            }
        }

        private TaxType build() {
            return new TaxType(val[0], val[1], val[2], money(3), val[4], bool(5));
        }

        @Override
        protected void calculate() throws Exception {
            if (existing == null) {
                if (Store.taxTypeIdTaken(val[0], null)) throw new DuplicateRecordException("Tax type ID " + val[0] + " already exists.");
                if (Store.taxCodeTaken(val[1], null)) throw new DuplicateRecordException("Tax code " + val[1] + " already exists.");
            }
            TaxType t = build();
            t.validate();
            say("Rate check passed. Example: taxable amount 1000.00 x " + t.getRate().toPlainString() + "% / 100 = "
                    + t.calculateTax(new BigDecimal("1000.00")).toPlainString() + " (fictional rate, teaching only).");
        }

        @Override
        protected void save() throws Exception {
            TaxType t = build();
            t.validate();
            if (existing == null) {
                if (Store.taxTypeIdTaken(t.getTaxTypeId(), null)) throw new DuplicateRecordException("Tax type ID " + t.getTaxTypeId() + " already exists.");
                if (Store.taxCodeTaken(t.getTaxCode(), null)) throw new DuplicateRecordException("Tax code " + t.getTaxCode() + " already exists.");
                Store.add(t);
                System.out.println("  Tax type " + t.getTaxName() + " (" + t.getTaxCode() + ") registered.");
            } else {
                existing.setTaxName(t.getTaxName());
                existing.setRate(t.getRate());
                existing.setFilingFrequency(t.getFilingFrequency());
                existing.setActive(t.isActive());
                System.out.println("  Tax type " + existing.getTaxCode() + " updated.");
            }
            savedKey = t.getTaxCode();
        }
    }

    // ================================================================== TAX OBLIGATION
    static final class ObligationForm extends Form {
        private final TaxObligation existing;

        ObligationForm(TaxObligation existing) {
            super(existing == null ? "CREATE TAX OBLIGATION" : "UPDATE TAX OBLIGATION",
                    new String[]{"IDENTIFICATION / PREREQUISITES", "TAX PERIOD", "VALIDATION / CALCULATIONS"},
                    new String[][]{
                        {"Obligation ID", "String", "unique, 3-30, A-Z 0-9 - _", "1"},
                        {"Taxpayer", "RegisteredTaxpayer", "TIN of an ACTIVE taxpayer", "1"},
                        {"Tax type", "TaxType", "code of an ACTIVE tax type", "1"},
                        {"Period start", "LocalDate", "YYYY-MM-DD", "2"},
                        {"Period end", "LocalDate", "YYYY-MM-DD, >= period start", "2"},
                        {"Due date", "LocalDate", "YYYY-MM-DD, >= period end", "2"}});
            this.existing = existing;
            if (existing != null) {
                val[0] = existing.getObligationId();
                val[1] = existing.getTaxpayer().getTin();
                val[2] = existing.getTaxType().getTaxCode();
                val[3] = existing.getPeriodStart().toString();
                val[4] = existing.getPeriodEnd().toString();
                val[5] = existing.getDueDate().toString();
                lock(0, 1, 2);
            }
        }

        @Override
        protected void beforeStart() throws Exception {
            if (existing == null) {
                Store.ensureRoom("tax obligations", Store.obligationCount(), Store.CAP_OBLIGATION);
            } else {
                TaxDeclaration d = Store.activeDeclaration(existing);
                if (d != null) {
                    throw new ValidationException("Obligation " + existing.getObligationId() + " already has declaration "
                            + d.getDeclarationId() + " and can no longer be updated.");
                }
            }
        }

        @Override
        protected String registerPrerequisite(int i) {
            if (i == 1) return PartyForms.registerTaxpayerNow();
            if (i == 2) {
                Form f = new TaxTypeForm(null);
                return f.run() ? f.savedKey : null;
            }
            return null;
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String v = Validators.id("Obligation ID", raw, 3, 30);
                    if (Store.obligationIdTaken(v, existing)) throw new DuplicateRecordException("Obligation ID " + v + " already exists.");
                    return v;
                }
                case 1: {
                    String key = raw.trim();
                    RegisteredTaxpayer t = Store.findTaxpayer(key);
                    if (t == null) throw new PrerequisiteMissingException("Taxpayer '" + key + "' is not registered (enter a 9-digit TIN).");
                    if (!t.isActive()) throw new ValidationException("Taxpayer " + t.getDisplayName() + " is " + t.getTaxpayerStatus() + "; only ACTIVE taxpayers can have obligations.");
                    return t.getTin();
                }
                case 2: {
                    String key = raw.trim();
                    TaxType tt = Store.findTaxType(key);
                    if (tt == null) throw new PrerequisiteMissingException("Tax type '" + key + "' does not exist (enter a tax code).");
                    if (!tt.isActive()) throw new ValidationException("Tax type " + tt.getDisplayName() + " is not active.");
                    return tt.getTaxCode();
                }
                case 3: {
                    LocalDate d = Validators.parseDate("Period start", raw);
                    if (has(4) && d.isAfter(date(4))) throw new InvalidTaxPeriodException("Period start (" + d + ") must be on or before period end (" + val[4] + ").");
                    return d.toString();
                }
                case 4: {
                    LocalDate d = Validators.parseDate("Period end", raw);
                    if (has(3) && d.isBefore(date(3))) throw new InvalidTaxPeriodException("Period end (" + d + ") must be on or after period start (" + val[3] + ").");
                    if (has(5) && date(5).isBefore(d)) throw new InvalidTaxPeriodException("Period end (" + d + ") cannot be after the due date (" + val[5] + ").");
                    return d.toString();
                }
                default: {
                    LocalDate d = Validators.parseDate("Due date", raw);
                    if (has(4) && d.isBefore(date(4))) throw new InvalidTaxPeriodException("Due date (" + d + ") must not precede the period end (" + val[4] + ").");
                    return d.toString();
                }
            }
        }

        private void checkAll() throws Exception {
            RegisteredTaxpayer t = Store.findTaxpayer(val[1]);
            TaxType tt = Store.findTaxType(val[2]);
            if (t == null) throw new RecordNotFoundException("Taxpayer " + val[1] + " no longer exists.");
            if (tt == null) throw new RecordNotFoundException("Tax type " + val[2] + " no longer exists.");
            if (!t.isActive()) throw new ValidationException("Taxpayer " + t.getDisplayName() + " is not ACTIVE.");
            if (!tt.isActive()) throw new ValidationException("Tax type " + tt.getDisplayName() + " is not active.");
            LocalDate s = date(3);
            LocalDate e = date(4);
            LocalDate d = date(5);
            if (s.isAfter(e)) throw new InvalidTaxPeriodException("Period start (" + s + ") must be on or before period end (" + e + ").");
            if (d.isBefore(e)) throw new InvalidTaxPeriodException("Due date (" + d + ") must not precede the period end (" + e + ").");
            TaxObligation clash = Store.findOverlap(t, tt, s, e, existing);
            if (clash != null) {
                throw new InvalidTaxPeriodException("Period overlaps obligation " + clash.getObligationId() + " ("
                        + clash.getPeriodStart() + ".." + clash.getPeriodEnd() + ") of the same taxpayer and tax type.");
            }
        }

        @Override
        protected void calculate() throws Exception {
            checkAll();
            RegisteredTaxpayer t = Store.findTaxpayer(val[1]);
            TaxType tt = Store.findTaxType(val[2]);
            say("Taxpayer " + t.getDisplayName() + " is ACTIVE; tax type " + tt.getDisplayName() + " is active ("
                    + tt.getRate().toPlainString() + "%, " + tt.getFilingFrequency() + ").");
            say("Period " + val[3] + " to " + val[4] + " (" + (ChronoUnit.DAYS.between(date(3), date(4)) + 1) + " days), due " + val[5]
                    + ". No overlapping obligation exists.");
        }

        @Override
        protected void save() throws Exception {
            checkAll();
            RegisteredTaxpayer t = Store.findTaxpayer(val[1]);
            TaxType tt = Store.findTaxType(val[2]);
            TaxObligation o = new TaxObligation(val[0], t, tt, date(3), date(4), date(5));
            o.validate();
            if (existing == null) {
                if (Store.obligationIdTaken(o.getObligationId(), null)) throw new DuplicateRecordException("Obligation ID " + o.getObligationId() + " already exists.");
                Store.add(o);
                System.out.println("  Obligation " + o.getObligationId() + " created for TIN " + t.getTin() + ".");
            } else {
                existing.setPeriodStart(o.getPeriodStart());
                existing.setPeriodEnd(o.getPeriodEnd());
                existing.setDueDate(o.getDueDate());
                System.out.println("  Obligation " + existing.getObligationId() + " updated.");
            }
            savedKey = o.getObligationId();
        }
    }

    // ================================================================== TAX DECLARATION
    static final class DeclarationForm extends Form {
        private final TaxDeclaration existing;

        DeclarationForm(TaxDeclaration existing) {
            super(existing == null ? "FILE TAX DECLARATION" : "UPDATE TAX DECLARATION",
                    new String[]{"IDENTIFICATION / PREREQUISITE", "DECLARATION DETAILS", "VALIDATION / CALCULATIONS"},
                    new String[][]{
                        {"Declaration ID", "String", "unique, 3-30, A-Z 0-9 - _", "1"},
                        {"Obligation", "TaxObligation", "obligation ID", "1"},
                        {"Filing date", "LocalDate", "YYYY-MM-DD, not future", "2"},
                        {"Taxable amount", "BigDecimal", ">= 0, 2 dp", "2"},
                        {"Declared tax", "BigDecimal", "taxable x rate / 100 (+-0.01)", "2"},
                        {"Status", "String", "auto FILED/LATE (update: REJECTED)", "3"}});
            this.existing = existing;
            if (existing == null) {
                lock(5);
            } else {
                val[0] = existing.getDeclarationId();
                val[1] = existing.getObligation().getObligationId();
                val[2] = existing.getFilingDate().toString();
                val[3] = existing.getTaxableAmount().toPlainString();
                val[4] = existing.getDeclaredTax().toPlainString();
                val[5] = existing.getStatus();
                lock(0, 1, 2);
            }
        }

        /** Used when a declaration is registered as a prerequisite for a given obligation. */
        DeclarationForm(String presetObligationId) {
            this((TaxDeclaration) null);
            val[1] = presetObligationId;
        }

        private TaxObligation obligation() {
            return Store.findObligation(val[1]);
        }

        @Override
        protected void beforeStart() throws Exception {
            if (existing == null) {
                Store.ensureRoom("tax declarations", Store.declarationCount(), Store.CAP_DECLARATION);
            } else if (!TaxDeclaration.FILED.equals(existing.getStatus()) && !TaxDeclaration.LATE.equals(existing.getStatus())) {
                throw new InvalidStatusTransitionException("Declaration " + existing.getDeclarationId() + " is " + existing.getStatus()
                        + " and can no longer be updated (only FILED or LATE declarations can).");
            }
        }

        @Override
        protected String registerPrerequisite(int i) {
            if (i != 1) return null;
            Form f = new ObligationForm(null);
            return f.run() ? f.savedKey : null;
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String v = Validators.id("Declaration ID", raw, 3, 30);
                    if (Store.declarationIdTaken(v, existing)) throw new DuplicateRecordException("Declaration ID " + v + " already exists.");
                    return v;
                }
                case 1: {
                    String key = raw.trim();
                    TaxObligation o = Store.findObligation(key);
                    if (o == null) throw new PrerequisiteMissingException("Obligation '" + key + "' does not exist.");
                    if (!o.isActive()) throw new ValidationException("Obligation " + o.getObligationId() + " is not active (its taxpayer or tax type is inactive).");
                    TaxDeclaration other = Store.activeDeclaration(o);
                    if (other != null && existing == null) {
                        throw new DuplicateRecordException("Obligation " + o.getObligationId() + " already has an active declaration ("
                                + other.getDeclarationId() + ", " + other.getStatus() + "). Only one active declaration is allowed per obligation.");
                    }
                    return o.getObligationId();
                }
                case 2: {
                    LocalDate d = Validators.parseDate("Filing date", raw);
                    Validators.notFuture("Filing date", d);
                    if (has(1) && d.isBefore(obligation().getPeriodStart())) {
                        throw new ValidationException("Filing date (" + d + ") cannot precede the period start (" + obligation().getPeriodStart() + ").");
                    }
                    return d.toString();
                }
                case 3:
                    return Validators.parseMoney("Taxable amount", raw, false).toPlainString();
                case 4: {
                    BigDecimal declared = Validators.parseMoney("Declared tax", raw, false);
                    if (has(1) && has(3)) {
                        BigDecimal expected = obligation().getTaxType().calculateTax(money(3));
                        if (declared.subtract(expected).abs().compareTo(Validators.TOLERANCE) > 0) {
                            throw new InvalidTaxCalculationException("Declared tax " + declared.toPlainString() + " does not match the expected tax "
                                    + expected.toPlainString() + " (" + val[3] + " x " + obligation().getTaxType().getRate().toPlainString() + " / 100, tolerance 0.01).");
                        }
                    }
                    return declared.toPlainString();
                }
                default: {
                    String v = Validators.choice("Status", raw, "FILED", "LATE", "REJECTED", "ASSESSED");
                    Validators.checkTransition("DECLARATION", existing.getStatus(), v);
                    if (v.equals("ASSESSED")) {
                        throw new InvalidStatusTransitionException("A declaration becomes ASSESSED only when an assessment is created for it.");
                    }
                    if (!v.equals("REJECTED") && !v.equals(existing.getStatus())) {
                        throw new InvalidStatusTransitionException("FILED / LATE is set automatically from the filing date and cannot be edited.");
                    }
                    return v;
                }
            }
        }

        @Override
        protected void calculate() throws Exception {
            TaxObligation o = obligation();
            if (o == null) throw new RecordNotFoundException("Obligation " + val[1] + " no longer exists.");
            if (!o.isActive()) throw new ValidationException("Obligation " + o.getObligationId() + " is not active.");
            TaxDeclaration other = Store.activeDeclaration(o);
            if (other != null && other != existing) {
                throw new DuplicateRecordException("Obligation " + o.getObligationId() + " already has an active declaration (" + other.getDeclarationId() + ").");
            }
            LocalDate filing = date(2);
            if (filing.isBefore(o.getPeriodStart())) throw new ValidationException("Filing date cannot precede the period start (" + o.getPeriodStart() + ").");
            BigDecimal expected = o.getTaxType().calculateTax(money(3));
            say("Tax rate " + o.getTaxType().getRate().toPlainString() + "%: expected tax = " + val[3] + " x rate / 100 = " + expected.toPlainString()
                    + "; declared tax = " + val[4] + ".");
            if (money(4).subtract(expected).abs().compareTo(Validators.TOLERANCE) > 0) {
                throw new InvalidTaxCalculationException("Declared tax " + val[4] + " does not match the expected tax " + expected.toPlainString()
                        + " - correct field 04 (taxable amount) or 05 (declared tax).");
            }
            boolean late = filing.isAfter(o.getDueDate());
            if (!"REJECTED".equals(val[5])) {
                val[5] = late ? TaxDeclaration.LATE : TaxDeclaration.FILED;
            }
            if (late) {
                say("Due date " + o.getDueDate() + ", filed " + filing + ": LATE by " + ChronoUnit.DAYS.between(o.getDueDate(), filing)
                        + " day(s). The filing date is kept exactly as entered; a late-filing penalty can be recorded (menu 13).");
            } else {
                say("Due date " + o.getDueDate() + ", filed " + filing + ": on time.");
            }
        }

        @Override
        protected void save() throws Exception {
            TaxObligation o = obligation();
            if (o == null) throw new RecordNotFoundException("Obligation " + val[1] + " no longer exists.");
            TaxDeclaration other = Store.activeDeclaration(o);
            if (other != null && other != existing) throw new DuplicateRecordException("Obligation " + o.getObligationId() + " already has an active declaration.");
            TaxDeclaration d = new TaxDeclaration(val[0], o, date(2), money(3), money(4), val[5]);
            d.validate();
            if (existing == null) {
                if (Store.declarationIdTaken(d.getDeclarationId(), null)) throw new DuplicateRecordException("Declaration ID " + d.getDeclarationId() + " already exists.");
                Store.add(d);
                System.out.println("  Declaration " + d.getDeclarationId() + " filed (" + d.getStatus() + ").");
            } else {
                existing.setTaxableAmount(d.getTaxableAmount());
                existing.setDeclaredTax(d.getDeclaredTax());
                existing.setStatus(d.getStatus());
                System.out.println("  Declaration " + existing.getDeclarationId() + " updated (" + existing.getStatus() + ").");
            }
            savedKey = d.getDeclarationId();
        }
    }

    // ================================================================== TAX ASSESSMENT
    static final class AssessmentForm extends Form {
        private final TaxAssessment existing;

        AssessmentForm(TaxAssessment existing) {
            super(existing == null ? "ASSESS DECLARATION" : "UPDATE TAX ASSESSMENT",
                    new String[]{"IDENTIFICATION / PREREQUISITE", "ASSESSMENT DETAILS", "VALIDATION / CALCULATIONS"},
                    new String[][]{
                        {"Assessment ID", "String", "unique, 3-30, A-Z 0-9 - _", "1"},
                        {"Declaration", "TaxDeclaration", "declaration ID (not REJECTED)", "1"},
                        {"Assessed tax", "BigDecimal", "taxable x rate / 100 (+-0.01)", "2"},
                        {"Adjustment amount", "BigDecimal", "may be negative, 2 dp", "2"},
                        {"Assessment date", "LocalDate", "YYYY-MM-DD, >= filing date", "2"},
                        {"Status", "String", "auto DRAFT (update: CONFIRMED/CANCELLED)", "3"}});
            this.existing = existing;
            if (existing == null) {
                lock(5);
            } else {
                val[0] = existing.getAssessmentId();
                val[1] = existing.getDeclaration().getDeclarationId();
                val[2] = existing.getAssessedTax().toPlainString();
                val[3] = existing.getAdjustmentAmount().toPlainString();
                val[4] = existing.getAssessmentDate().toString();
                val[5] = existing.getStatus();
                lock(0, 1);
                if (TaxAssessment.CONFIRMED.equals(existing.getStatus())) {
                    lock(2, 4);
                }
            }
        }

        private TaxDeclaration declaration() {
            return Store.findDeclaration(val[1]);
        }

        @Override
        protected void beforeStart() throws Exception {
            if (existing == null) {
                Store.ensureRoom("tax assessments", Store.assessmentCount(), Store.CAP_ASSESSMENT);
            } else if (TaxAssessment.CANCELLED.equals(existing.getStatus())) {
                throw new InvalidStatusTransitionException("Assessment " + existing.getAssessmentId() + " is CANCELLED (a final status) and cannot be updated.");
            }
        }

        @Override
        protected void onEnter(int s) {
            if (s == 2 && has(1)) {
                TaxDeclaration d = declaration();
                System.out.println("  Declaration " + d.getDeclarationId() + ": taxable " + d.getTaxableAmount().toPlainString() + ", declared tax "
                        + d.getDeclaredTax().toPlainString() + ", expected tax " + d.getObligation().getTaxType().calculateTax(d.getTaxableAmount()).toPlainString() + ".");
            }
        }

        @Override
        protected String registerPrerequisite(int i) {
            if (i != 1) return null;
            Form f = new DeclarationForm((TaxDeclaration) null);
            return f.run() ? f.savedKey : null;
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String v = Validators.id("Assessment ID", raw, 3, 30);
                    if (Store.assessmentIdTaken(v, existing)) throw new DuplicateRecordException("Assessment ID " + v + " already exists.");
                    return v;
                }
                case 1: {
                    String key = raw.trim();
                    TaxDeclaration d = Store.findDeclaration(key);
                    if (d == null) throw new PrerequisiteMissingException("Declaration '" + key + "' does not exist.");
                    if (TaxDeclaration.REJECTED.equals(d.getStatus())) {
                        throw new InvalidStatusTransitionException("Declaration " + d.getDeclarationId() + " is REJECTED and cannot be assessed.");
                    }
                    TaxAssessment live = Store.liveAssessment(d);
                    if (live != null && existing == null) {
                        throw new DuplicateRecordException("Declaration " + d.getDeclarationId() + " already has assessment " + live.getAssessmentId() + " (" + live.getStatus() + ").");
                    }
                    return d.getDeclarationId();
                }
                case 2: {
                    BigDecimal v = Validators.parseMoney("Assessed tax", raw, false);
                    if (has(1)) {
                        TaxDeclaration d = declaration();
                        BigDecimal expected = d.getObligation().getTaxType().calculateTax(d.getTaxableAmount());
                        if (v.subtract(expected).abs().compareTo(Validators.TOLERANCE) > 0) {
                            throw new InvalidTaxCalculationException("Assessed tax " + v.toPlainString() + " does not match the expected tax " + expected.toPlainString()
                                    + " (use the adjustment amount for any authorized difference).");
                        }
                    }
                    return v.toPlainString();
                }
                case 3:
                    return Validators.parseMoney("Adjustment amount", raw, true).toPlainString();
                case 4: {
                    LocalDate d = Validators.parseDate("Assessment date", raw);
                    Validators.notFuture("Assessment date", d);
                    if (has(1) && d.isBefore(declaration().getFilingDate())) {
                        throw new ValidationException("Assessment date (" + d + ") cannot precede the filing date (" + declaration().getFilingDate() + ").");
                    }
                    return d.toString();
                }
                default: {
                    String v = Validators.choice("Status", raw, "DRAFT", "CONFIRMED", "CANCELLED");
                    Validators.checkTransition("ASSESSMENT", existing.getStatus(), v);
                    return v;
                }
            }
        }

        private void checkAll() throws Exception {
            TaxDeclaration d = declaration();
            if (d == null) throw new RecordNotFoundException("Declaration " + val[1] + " no longer exists.");
            if (TaxDeclaration.REJECTED.equals(d.getStatus())) {
                throw new InvalidStatusTransitionException("Declaration " + d.getDeclarationId() + " is REJECTED and cannot be assessed.");
            }
            TaxAssessment live = Store.liveAssessment(d);
            if (live != null && live != existing) {
                throw new DuplicateRecordException("Declaration " + d.getDeclarationId() + " already has assessment " + live.getAssessmentId() + ".");
            }
            BigDecimal expected = d.getObligation().getTaxType().calculateTax(d.getTaxableAmount());
            if (money(2).subtract(expected).abs().compareTo(Validators.TOLERANCE) > 0) {
                throw new InvalidTaxCalculationException("Assessed tax " + val[2] + " does not match the expected tax " + expected.toPlainString() + ".");
            }
            BigDecimal total = money(2).add(money(3));
            if (total.signum() < 0) {
                throw new InvalidTaxCalculationException("Assessment total (" + total.toPlainString() + ") cannot be negative - reduce the adjustment.");
            }
            if (date(4).isBefore(d.getFilingDate())) {
                throw new ValidationException("Assessment date cannot precede the filing date (" + d.getFilingDate() + ").");
            }
            if (existing != null && TaxAssessment.CANCELLED.equals(val[5]) && Store.paymentsTotal(existing).signum() > 0) {
                throw new ValidationException("Assessment " + existing.getAssessmentId() + " has payments recorded and cannot be cancelled.");
            }
        }

        @Override
        protected void calculate() throws Exception {
            checkAll();
            BigDecimal total = money(2).add(money(3));
            say("Assessed tax " + val[2] + " + adjustment " + val[3] + " = total " + total.toPlainString() + " (not negative).");
            TaxDeclaration d = declaration();
            if (existing == null) {
                val[5] = TaxAssessment.DRAFT;
                say("Status will be DRAFT; it must be CONFIRMED (menu 8) before payments are accepted.");
            } else {
                BigDecimal after = total.add(Store.penaltiesTotal(d.getObligation())).subtract(Store.paymentsTotal(existing)).add(Store.approvedRefundsTotal(existing));
                say("Balance after this change: " + after.toPlainString() + (after.signum() < 0 ? " (OVERPAYMENT - a refund can be requested)." : "."));
            }
        }

        @Override
        protected void save() throws Exception {
            checkAll();
            TaxDeclaration d = declaration();
            TaxAssessment a = new TaxAssessment(val[0], d, money(2), money(3), date(4), val[5]);
            a.validate();
            if (existing == null) {
                if (Store.assessmentIdTaken(a.getAssessmentId(), null)) throw new DuplicateRecordException("Assessment ID " + a.getAssessmentId() + " already exists.");
                Store.add(a);
                d.setStatus(TaxDeclaration.ASSESSED);
                System.out.println("  Assessment " + a.getAssessmentId() + " saved as DRAFT; declaration " + d.getDeclarationId() + " is now ASSESSED.");
            } else {
                existing.setAssessedTax(a.getAssessedTax());
                existing.setAdjustmentAmount(a.getAdjustmentAmount());
                existing.setAssessmentDate(a.getAssessmentDate());
                existing.setStatus(a.getStatus());
                if (TaxAssessment.CANCELLED.equals(a.getStatus())) {
                    d.setStatus(d.isFiledLate() ? TaxDeclaration.LATE : TaxDeclaration.FILED);
                    System.out.println("  Assessment cancelled; declaration " + d.getDeclarationId() + " returned to " + d.getStatus() + ".");
                }
                System.out.println("  Assessment " + existing.getAssessmentId() + " updated (" + existing.getStatus() + ").");
            }
            savedKey = a.getAssessmentId();
        }
    }

    // ================================================================== CONFIRM ASSESSMENT
    static final class ConfirmAssessmentForm extends Form {
        ConfirmAssessmentForm() {
            super("CONFIRM ASSESSMENT",
                    new String[]{"SELECT DRAFT ASSESSMENT", "-", "VALIDATION / CALCULATIONS"},
                    new String[][]{{"Assessment ID", "TaxAssessment", "a DRAFT assessment", "1"}});
        }

        /** Used when an assessment was just registered and should be confirmed straight away. */
        ConfirmAssessmentForm(String presetId) {
            this();
            val[0] = presetId;
        }

        private TaxAssessment target() {
            return Store.findAssessment(val[0]);
        }

        @Override
        protected String registerPrerequisite(int i) {
            Form f = new AssessmentForm(null);
            return f.run() ? f.savedKey : null;
        }

        @Override
        protected String normalize(int i, String raw) throws Exception {
            String key = raw.trim();
            TaxAssessment a = Store.findAssessment(key);
            if (a == null) throw new PrerequisiteMissingException("Assessment '" + key + "' does not exist.");
            if (!TaxAssessment.DRAFT.equals(a.getStatus())) {
                throw new InvalidStatusTransitionException("Assessment " + a.getAssessmentId() + " is " + a.getStatus()
                        + "; only DRAFT assessments can be confirmed.");
            }
            return a.getAssessmentId();
        }

        @Override
        protected void calculate() throws Exception {
            TaxAssessment a = target();
            if (a == null) throw new RecordNotFoundException("Assessment " + val[0] + " no longer exists.");
            Validators.checkTransition("ASSESSMENT", a.getStatus(), "CONFIRMED");
            a.validate();
            if (TaxDeclaration.REJECTED.equals(a.getDeclaration().getStatus())) {
                throw new InvalidStatusTransitionException("The declaration was rejected; the assessment cannot be confirmed.");
            }
            BigDecimal pen = Store.penaltiesTotal(a.getDeclaration().getObligation());
            say("Total assessed " + a.getTotalAssessed().toPlainString() + " + applicable penalties " + pen.toPlainString()
                    + " = amount due " + a.getTotalAssessed().add(pen).toPlainString() + " once confirmed.");
        }

        @Override
        protected void save() throws Exception {
            TaxAssessment a = target();
            if (a == null) throw new RecordNotFoundException("Assessment " + val[0] + " no longer exists.");
            Validators.checkTransition("ASSESSMENT", a.getStatus(), "CONFIRMED");
            a.validate();
            a.setStatus(TaxAssessment.CONFIRMED);
            System.out.println("  Assessment " + a.getAssessmentId() + " is now CONFIRMED; payments can be recorded against it.");
            savedKey = a.getAssessmentId();
        }
    }
}
