package com.auca.main;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.abstracts.TaxParty;
import com.auca.corporatetaxpayer.CorporateTaxpayer;
import com.auca.exceptions.DuplicateRecordException;
import com.auca.individualtaxpayer.IndividualTaxpayer;
import com.auca.revenueofficer.RevenueOfficer;
import java.time.LocalDate;

/** Forms that register / update people: individual taxpayers, corporate taxpayers and revenue officers. */
final class PartyForms {
    private PartyForms() {
    }

    private static String[][] join(String[][] a, String[][] b) {
        String[][] r = new String[a.length + b.length][];
        for (int i = 0; i < a.length; i++) r[i] = a[i];
        for (int i = 0; i < b.length; i++) r[a.length + i] = b[i];
        return r;
    }

    private static String[][] partyRows(String who) {
        return new String[][]{
            {"Party ID", "String", "unique, 4-30, A-Z 0-9 - _", "1"},
            {"First name" + who, "String", "2-60", "1"},
            {"Last name" + who, "String", "2-60", "1"},
            {"Email", "String", "valid email, max 120", "1"},
            {"Phone number", "String", "10-15 digits, optional +", "1"},
            {"Date of birth" + who, "LocalDate", "YYYY-MM-DD", "1"}};
    }

    private static final String[][] TAXPAYER_ROWS = {
        {"TIN", "String", "exactly 9 digits, unique", "2"},
        {"Registration date", "LocalDate", "YYYY-MM-DD, not future", "2"},
        {"Taxpayer status", "String", "ACTIVE/INACTIVE/SUSPENDED", "2"},
        {"District", "String", "2-60", "2"},
        {"Sector", "String", "2-60", "2"},
        {"Tax office", "String", "2-60", "2"}};

    /** Offers to register a taxpayer now; returns the new TIN or null. */
    static String registerTaxpayerNow() {
        String c = Input.ask("  Register [1] Individual taxpayer   [2] Corporate taxpayer   [0] Back : ");
        Form f = c.equals("1") ? new IndividualForm(null) : c.equals("2") ? new CorporateForm(null) : null;
        if (f == null) return null;
        return f.run() ? f.savedKey : null;
    }

    /** Offers to register an officer now; returns the new staff number or null. */
    static String registerOfficerNow() {
        Form f = new OfficerForm(null);
        return f.run() ? f.savedKey : null;
    }

    // ================================================================== shared base for all people
    abstract static class PartyBase extends Form {
        protected final TaxParty existing;
        private final int dateRef;

        PartyBase(String title, String[] steps, String[][] spec, TaxParty existing, int dateRef) {
            super(title, steps, spec);
            this.existing = existing;
            this.dateRef = dateRef;
        }

        protected final void fillParty(TaxParty p) {
            val[0] = p.getPartyId();
            val[1] = p.getFirstName();
            val[2] = p.getLastName();
            val[3] = p.getEmail();
            val[4] = p.getPhoneNumber();
            val[5] = p.getDateOfBirth().toString();
        }

        protected abstract String normalizeRest(int i, String raw) throws Exception;

        @Override
        protected final String normalize(int i, String raw) throws Exception {
            switch (i) {
                case 0: {
                    String v = Validators.id("Party ID", raw, 4, 30);
                    if (Store.partyIdTaken(v, existing)) {
                        throw new DuplicateRecordException("Party ID '" + v + "' is already used by another person.");
                    }
                    return v;
                }
                case 1:
                    return Validators.personName("First name", raw);
                case 2:
                    return Validators.personName("Last name", raw);
                case 3:
                    return Validators.email(raw);
                case 4:
                    return Validators.phone(raw);
                case 5: {
                    LocalDate d = Validators.parseDate("Date of birth", raw);
                    Validators.birthDate("Date of birth", d);
                    if (has(dateRef)) {
                        Validators.before("Date of birth", d, "the registration / hire date", date(dateRef));
                    }
                    return d.toString();
                }
                default:
                    return normalizeRest(i, raw);
            }
        }
    }

    // ================================================================== shared base for both taxpayer types (fields 0-11)
    abstract static class TaxpayerBase extends PartyBase {
        TaxpayerBase(String title, String[] steps, String[][] ownRows, String who, TaxParty existing) {
            super(title, steps, join(join(partyRows(who), TAXPAYER_ROWS), ownRows), existing, 7);
        }

        protected final void fillTaxpayer(RegisteredTaxpayer t) {
            fillParty(t);
            val[6] = t.getTin();
            val[7] = t.getRegistrationDate().toString();
            val[8] = t.getTaxpayerStatus();
            val[9] = t.getDistrict();
            val[10] = t.getSector();
            val[11] = t.getTaxOffice();
        }

        protected abstract String normalizeOwn(int i, String raw) throws Exception;

        protected abstract void calculateOwn(LocalDate registration) throws Exception;

        @Override
        protected final String normalizeRest(int i, String raw) throws Exception {
            switch (i) {
                case 6: {
                    String v = Validators.digits("TIN", raw, 9);
                    if (Store.tinTaken(v, existing)) {
                        throw new DuplicateRecordException("TIN " + v + " is already registered (TINs are unique across individual AND corporate taxpayers).");
                    }
                    return v;
                }
                case 7: {
                    LocalDate d = Validators.parseDate("Registration date", raw);
                    Validators.notFuture("Registration date", d);
                    if (has(5)) {
                        Validators.before("Date of birth", date(5), "registration date", d);
                    }
                    return d.toString();
                }
                case 8: {
                    String v = Validators.choice("Taxpayer status", raw, "ACTIVE", "INACTIVE", "SUSPENDED");
                    if (existing != null) {
                        Validators.checkTransition("TAXPAYER", ((RegisteredTaxpayer) existing).getTaxpayerStatus(), v);
                    }
                    return v;
                }
                case 9:
                    return Validators.text("District", raw, 2, 60);
                case 10:
                    return Validators.text("Sector", raw, 2, 60);
                case 11:
                    return Validators.text("Tax office", raw, 2, 60);
                default:
                    return normalizeOwn(i, raw);
            }
        }

        @Override
        protected final void calculate() throws Exception {
            LocalDate reg = date(7);
            Validators.before("Date of birth", date(5), "registration date", reg);
            if (existing == null) {
                if (Store.partyIdTaken(val[0], null)) {
                    throw new DuplicateRecordException("Party ID '" + val[0] + "' is already used by another person.");
                }
                if (Store.tinTaken(val[6], null)) {
                    throw new DuplicateRecordException("TIN " + val[6] + " is already registered.");
                }
            }
            calculateOwn(reg);
            say("Dates are consistent and all unique identifiers are free.");
        }
    }

    // ================================================================== INDIVIDUAL TAXPAYER
    static final class IndividualForm extends TaxpayerBase {
        private static final String[][] OWN = {
            {"National ID", "String", "exactly 16 digits, unique", "3"},
            {"Occupation", "String", "2-60", "3"},
            {"Business name", "String", "2-100", "3"},
            {"Business start date", "LocalDate", "YYYY-MM-DD, before registration", "3"},
            {"Annual turnover", "BigDecimal", ">= 0, 2 dp, max 999999999999.99", "3"},
            {"Resident", "boolean", "YES/NO", "3"}};

        IndividualForm(IndividualTaxpayer existing) {
            super(existing == null ? "REGISTER INDIVIDUAL TAXPAYER" : "UPDATE INDIVIDUAL TAXPAYER",
                    new String[]{"PERSONAL DETAILS", "TAXPAYER REGISTRATION", "BUSINESS DETAILS"}, OWN, "", existing);
            if (existing != null) {
                fillTaxpayer(existing);
                val[12] = existing.getNationalId();
                val[13] = existing.getOccupation();
                val[14] = existing.getBusinessName();
                val[15] = existing.getBusinessStartDate().toString();
                val[16] = existing.getAnnualTurnover().toPlainString();
                val[17] = yn(existing.isResident());
                lock(0, 6, 7, 12);
            }
        }

        @Override
        protected void beforeStart() throws Exception {
            if (existing == null) {
                Store.ensureRoom("individual taxpayers", Store.individualCount(), Store.CAP_INDIVIDUAL);
            }
        }

        @Override
        protected String normalizeOwn(int i, String raw) throws Exception {
            switch (i) {
                case 12: {
                    String v = Validators.digits("National ID", raw, 16);
                    if (Store.nationalIdTaken(v, existing)) {
                        throw new DuplicateRecordException("National ID " + v + " is already registered.");
                    }
                    return v;
                }
                case 13:
                    return Validators.text("Occupation", raw, 2, 60);
                case 14:
                    return Validators.text("Business name", raw, 2, 100);
                case 15: {
                    LocalDate d = Validators.parseDate("Business start date", raw);
                    Validators.notFuture("Business start date", d);
                    if (has(7)) {
                        Validators.before("Business start date", d, "registration date", date(7));
                    }
                    return d.toString();
                }
                case 16:
                    return Validators.parseMoney("Annual turnover", raw, false).toPlainString();
                default:
                    return yn(Validators.yesNo("Resident", raw));
            }
        }

        @Override
        protected void calculateOwn(LocalDate registration) throws Exception {
            Validators.before("Business start date", date(15), "registration date", registration);
            if (existing == null && Store.nationalIdTaken(val[12], null)) {
                throw new DuplicateRecordException("National ID " + val[12] + " is already registered.");
            }
        }

        private IndividualTaxpayer build() {
            return new IndividualTaxpayer(val[0], val[1], val[2], val[3], val[4], date(5), val[6], date(7), val[8],
                    val[9], val[10], val[11], val[12], val[13], val[14], date(15), money(16), bool(17));
        }

        @Override
        protected void save() throws Exception {
            IndividualTaxpayer t = build();
            t.validate();
            if (existing == null) {
                if (Store.partyIdTaken(t.getPartyId(), null)) throw new DuplicateRecordException("Party ID '" + t.getPartyId() + "' already exists.");
                if (Store.tinTaken(t.getTin(), null)) throw new DuplicateRecordException("TIN " + t.getTin() + " already exists.");
                if (Store.nationalIdTaken(t.getNationalId(), null)) throw new DuplicateRecordException("National ID " + t.getNationalId() + " already exists.");
                Store.add(t);
                System.out.println("  Individual taxpayer " + t.getFirstName() + " " + t.getLastName() + " registered with TIN " + t.getTin() + ".");
            } else {
                IndividualTaxpayer e = (IndividualTaxpayer) existing;
                e.setFirstName(t.getFirstName());
                e.setLastName(t.getLastName());
                e.setEmail(t.getEmail());
                e.setPhoneNumber(t.getPhoneNumber());
                e.setDateOfBirth(t.getDateOfBirth());
                e.setTaxpayerStatus(t.getTaxpayerStatus());
                e.setDistrict(t.getDistrict());
                e.setSector(t.getSector());
                e.setTaxOffice(t.getTaxOffice());
                e.setOccupation(t.getOccupation());
                e.setBusinessName(t.getBusinessName());
                e.setBusinessStartDate(t.getBusinessStartDate());
                e.setAnnualTurnover(t.getAnnualTurnover());
                e.setResident(t.isResident());
                System.out.println("  Individual taxpayer TIN " + e.getTin() + " updated.");
            }
            savedKey = t.getTin();
        }
    }

    // ================================================================== CORPORATE TAXPAYER
    static final class CorporateForm extends TaxpayerBase {
        private static final String[][] OWN = {
            {"Company registration no", "String", "5-30 UPPERCASE A-Z 0-9 -, unique", "3"},
            {"Legal name", "String", "3-120", "3"},
            {"Incorporation date", "LocalDate", "YYYY-MM-DD, before registration", "3"},
            {"Business sector", "String", "2-60", "3"},
            {"Authorized representative", "String", "2-60", "3"},
            {"Annual turnover", "BigDecimal", ">= 0, 2 dp, max 999999999999.99", "3"}};

        CorporateForm(CorporateTaxpayer existing) {
            super(existing == null ? "REGISTER CORPORATE TAXPAYER" : "UPDATE CORPORATE TAXPAYER",
                    new String[]{"CONTACT PERSON DETAILS", "TAXPAYER REGISTRATION", "COMPANY DETAILS"}, OWN, " (contact)", existing);
            if (existing != null) {
                fillTaxpayer(existing);
                val[12] = existing.getCompanyRegistrationNo();
                val[13] = existing.getLegalName();
                val[14] = existing.getIncorporationDate().toString();
                val[15] = existing.getBusinessSector();
                val[16] = existing.getAuthorizedRepresentative();
                val[17] = existing.getAnnualTurnover().toPlainString();
                lock(0, 6, 7, 12);
            }
        }

        @Override
        protected void beforeStart() throws Exception {
            if (existing == null) {
                Store.ensureRoom("corporate taxpayers", Store.corporateCount(), Store.CAP_CORPORATE);
            }
        }

        @Override
        protected String normalizeOwn(int i, String raw) throws Exception {
            switch (i) {
                case 12: {
                    String v = Validators.companyNo(raw);
                    if (Store.companyNoTaken(v, existing)) {
                        throw new DuplicateRecordException("Company registration number " + v + " is already registered.");
                    }
                    return v;
                }
                case 13:
                    return Validators.text("Legal name", raw, 3, 120);
                case 14: {
                    LocalDate d = Validators.parseDate("Incorporation date", raw);
                    Validators.notFuture("Incorporation date", d);
                    if (has(7)) {
                        Validators.before("Incorporation date", d, "registration date", date(7));
                    }
                    return d.toString();
                }
                case 15:
                    return Validators.text("Business sector", raw, 2, 60);
                case 16:
                    return Validators.text("Authorized representative", raw, 2, 60);
                default:
                    return Validators.parseMoney("Annual turnover", raw, false).toPlainString();
            }
        }

        @Override
        protected void calculateOwn(LocalDate registration) throws Exception {
            Validators.before("Incorporation date", date(14), "registration date", registration);
            if (existing == null && Store.companyNoTaken(val[12], null)) {
                throw new DuplicateRecordException("Company registration number " + val[12] + " is already registered.");
            }
        }

        private CorporateTaxpayer build() {
            return new CorporateTaxpayer(val[0], val[1], val[2], val[3], val[4], date(5), val[6], date(7), val[8],
                    val[9], val[10], val[11], val[12], val[13], date(14), val[15], val[16], money(17));
        }

        @Override
        protected void save() throws Exception {
            CorporateTaxpayer t = build();
            t.validate();
            if (existing == null) {
                if (Store.partyIdTaken(t.getPartyId(), null)) throw new DuplicateRecordException("Party ID '" + t.getPartyId() + "' already exists.");
                if (Store.tinTaken(t.getTin(), null)) throw new DuplicateRecordException("TIN " + t.getTin() + " already exists.");
                if (Store.companyNoTaken(t.getCompanyRegistrationNo(), null)) throw new DuplicateRecordException("Company number " + t.getCompanyRegistrationNo() + " already exists.");
                Store.add(t);
                System.out.println("  Corporate taxpayer " + t.getLegalName() + " registered with TIN " + t.getTin() + ".");
            } else {
                CorporateTaxpayer e = (CorporateTaxpayer) existing;
                e.setFirstName(t.getFirstName());
                e.setLastName(t.getLastName());
                e.setEmail(t.getEmail());
                e.setPhoneNumber(t.getPhoneNumber());
                e.setDateOfBirth(t.getDateOfBirth());
                e.setTaxpayerStatus(t.getTaxpayerStatus());
                e.setDistrict(t.getDistrict());
                e.setSector(t.getSector());
                e.setTaxOffice(t.getTaxOffice());
                e.setLegalName(t.getLegalName());
                e.setBusinessSector(t.getBusinessSector());
                e.setAuthorizedRepresentative(t.getAuthorizedRepresentative());
                e.setAnnualTurnover(t.getAnnualTurnover());
                System.out.println("  Corporate taxpayer TIN " + e.getTin() + " updated.");
            }
            savedKey = t.getTin();
        }
    }

    // ================================================================== REVENUE OFFICER
    static final class OfficerForm extends PartyBase {
        private static final String[][] OWN = {
            {"Staff number", "String", "unique, 3-20, A-Z 0-9 - _", "2"},
            {"Department", "String", "2-60", "2"},
            {"Role", "String", "OFFICER/SENIOR_OFFICER/SUPERVISOR/MANAGER", "2"},
            {"Hire date", "LocalDate", "YYYY-MM-DD, after birth, not future", "3"},
            {"Approval limit", "BigDecimal", ">= 0, 2 dp, max 999999999999.99", "3"},
            {"Active", "boolean", "YES/NO", "3"}};

        OfficerForm(RevenueOfficer existing) {
            super(existing == null ? "REGISTER REVENUE OFFICER" : "UPDATE REVENUE OFFICER",
                    new String[]{"PERSONAL DETAILS", "STAFF IDENTIFICATION", "EMPLOYMENT AND APPROVAL LIMIT"},
                    join(partyRows(""), OWN), existing, 9);
            if (existing != null) {
                fillParty(existing);
                val[6] = existing.getStaffNumber();
                val[7] = existing.getDepartment();
                val[8] = existing.getRole();
                val[9] = existing.getHireDate().toString();
                val[10] = existing.getApprovalLimit().toPlainString();
                val[11] = yn(existing.isActive());
                lock(0, 6);
            }
        }

        @Override
        protected void beforeStart() throws Exception {
            if (existing == null) {
                Store.ensureRoom("revenue officers", Store.officerCount(), Store.CAP_OFFICER);
            }
        }

        @Override
        protected String normalizeRest(int i, String raw) throws Exception {
            switch (i) {
                case 6: {
                    String v = Validators.id("Staff number", raw, 3, 20);
                    if (Store.staffNoTaken(v, existing)) {
                        throw new DuplicateRecordException("Staff number " + v + " is already used by another officer.");
                    }
                    return v;
                }
                case 7:
                    return Validators.text("Department", raw, 2, 60);
                case 8:
                    return Validators.choice("Role", raw, "OFFICER", "SENIOR_OFFICER", "SUPERVISOR", "MANAGER");
                case 9: {
                    LocalDate d = Validators.parseDate("Hire date", raw);
                    Validators.notFuture("Hire date", d);
                    if (has(5)) {
                        Validators.before("Date of birth", date(5), "hire date", d);
                    }
                    return d.toString();
                }
                case 10:
                    return Validators.parseMoney("Approval limit", raw, false).toPlainString();
                default:
                    return yn(Validators.yesNo("Active", raw));
            }
        }

        @Override
        protected void calculate() throws Exception {
            Validators.before("Date of birth", date(5), "hire date", date(9));
            if (existing == null) {
                if (Store.partyIdTaken(val[0], null)) throw new DuplicateRecordException("Party ID '" + val[0] + "' is already used.");
                if (Store.staffNoTaken(val[6], null)) throw new DuplicateRecordException("Staff number " + val[6] + " is already used.");
            }
            say("Dates are consistent and identifiers are unique. Officer will be "
                    + (bool(11) ? "ACTIVE and can approve up to " + val[10] + "." : "INACTIVE and cannot approve anything."));
        }

        private RevenueOfficer build() {
            return new RevenueOfficer(val[0], val[1], val[2], val[3], val[4], date(5), val[6], val[7], val[8],
                    date(9), money(10), bool(11));
        }

        @Override
        protected void save() throws Exception {
            RevenueOfficer o = build();
            o.validate();
            if (existing == null) {
                if (Store.partyIdTaken(o.getPartyId(), null)) throw new DuplicateRecordException("Party ID '" + o.getPartyId() + "' already exists.");
                if (Store.staffNoTaken(o.getStaffNumber(), null)) throw new DuplicateRecordException("Staff number " + o.getStaffNumber() + " already exists.");
                Store.add(o);
                System.out.println("  Revenue officer " + o.getFirstName() + " " + o.getLastName() + " registered with staff number " + o.getStaffNumber() + ".");
            } else {
                RevenueOfficer e = (RevenueOfficer) existing;
                e.setFirstName(o.getFirstName());
                e.setLastName(o.getLastName());
                e.setEmail(o.getEmail());
                e.setPhoneNumber(o.getPhoneNumber());
                e.setDateOfBirth(o.getDateOfBirth());
                e.setDepartment(o.getDepartment());
                e.setRole(o.getRole());
                e.setHireDate(o.getHireDate());
                e.setApprovalLimit(o.getApprovalLimit());
                e.setActive(o.isActive());
                System.out.println("  Revenue officer " + e.getStaffNumber() + " updated.");
            }
            savedKey = o.getStaffNumber();
        }
    }
}
