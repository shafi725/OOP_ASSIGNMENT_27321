package com.auca.individualtaxpayer;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.main.Validators;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Concrete class: a natural person registered as a taxpayer. */
public class IndividualTaxpayer extends RegisteredTaxpayer {
    private String nationalId;
    private String occupation;
    private String businessName;
    private LocalDate businessStartDate;
    private BigDecimal annualTurnover;
    private boolean resident;

    public IndividualTaxpayer(String partyId, String firstName, String lastName, String email,
                              String phoneNumber, LocalDate dateOfBirth, String tin,
                              LocalDate registrationDate, String taxpayerStatus, String district,
                              String sector, String taxOffice, String nationalId, String occupation,
                              String businessName, LocalDate businessStartDate,
                              BigDecimal annualTurnover, boolean resident) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth, tin, registrationDate,
                taxpayerStatus, district, sector, taxOffice);
        this.nationalId = nationalId;
        this.occupation = occupation;
        this.businessName = businessName;
        this.businessStartDate = businessStartDate;
        this.annualTurnover = annualTurnover;
        this.resident = resident;
    }

    public String getNationalId() { return nationalId; }
    public String getOccupation() { return occupation; }
    public String getBusinessName() { return businessName; }
    public LocalDate getBusinessStartDate() { return businessStartDate; }
    public boolean isResident() { return resident; }

    public void setOccupation(String occupation) { this.occupation = occupation; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }
    public void setBusinessStartDate(LocalDate businessStartDate) { this.businessStartDate = businessStartDate; }
    public void setAnnualTurnover(BigDecimal annualTurnover) { this.annualTurnover = annualTurnover; }
    public void setResident(boolean resident) { this.resident = resident; }

    @Override
    public BigDecimal getAnnualTurnover() {
        return annualTurnover;
    }

    @Override
    public String getTaxpayerCategory() {
        return "INDIVIDUAL";
    }

    @Override
    public String getRoleDescription() {
        return "Individual taxpayer (" + (resident ? "resident" : "non-resident") + ")";
    }

    @Override
    public String getDisplayName() {
        return getFirstName() + " " + getLastName() + " [TIN " + getTin() + "]";
    }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Validators.digits("National ID", nationalId, 16);
        Validators.text("Occupation", occupation, 2, 60);
        Validators.text("Business name", businessName, 2, 100);
        Validators.notFuture("Business start date", businessStartDate);
        Validators.before("Business start date", businessStartDate, "registration date", getRegistrationDate());
        Validators.checkMoney("Annual turnover", annualTurnover, false);
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- INDIVIDUAL TAXPAYER ----");
        super.printDetails();
        System.out.printf("  %-24s: %s%n", "National ID", nationalId);
        System.out.printf("  %-24s: %s%n", "Occupation", occupation);
        System.out.printf("  %-24s: %s%n", "Business name", businessName);
        System.out.printf("  %-24s: %s%n", "Business start date", businessStartDate);
        System.out.printf("  %-24s: %s%n", "Annual turnover", annualTurnover.toPlainString());
        System.out.printf("  %-24s: %s%n", "Resident", resident ? "YES" : "NO");
    }

    @Override
    public String getSummary() {
        return "INDIVIDUAL | TIN " + getTin() + " | " + getFirstName() + " " + getLastName() + " | " + getTaxpayerStatus()
                + " | turnover " + annualTurnover.toPlainString();
    }
}
