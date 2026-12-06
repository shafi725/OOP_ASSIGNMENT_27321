package com.auca.abstracts;

import com.auca.exceptions.ValidationException;
import com.auca.main.Validators;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Level 2 abstract class (extends the level 1 abstract class TaxParty):
 * a party registered with a TIN. Concrete subclasses: individual and corporate taxpayers.
 */
public abstract class RegisteredTaxpayer extends TaxParty {
    public static final String STATUS_ACTIVE = "ACTIVE";

    private String tin;
    private LocalDate registrationDate;
    private String taxpayerStatus;
    private String district;
    private String sector;
    private String taxOffice;

    protected RegisteredTaxpayer(String partyId, String firstName, String lastName, String email,
                                 String phoneNumber, LocalDate dateOfBirth, String tin,
                                 LocalDate registrationDate, String taxpayerStatus, String district,
                                 String sector, String taxOffice) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth);
        this.tin = tin;
        this.registrationDate = registrationDate;
        this.taxpayerStatus = taxpayerStatus;
        this.district = district;
        this.sector = sector;
        this.taxOffice = taxOffice;
    }

    public String getTin() { return tin; }
    public LocalDate getRegistrationDate() { return registrationDate; }
    public String getTaxpayerStatus() { return taxpayerStatus; }
    public String getDistrict() { return district; }
    public String getSector() { return sector; }
    public String getTaxOffice() { return taxOffice; }

    public void setTaxpayerStatus(String taxpayerStatus) { this.taxpayerStatus = taxpayerStatus; }
    public void setDistrict(String district) { this.district = district; }
    public void setSector(String sector) { this.sector = sector; }
    public void setTaxOffice(String taxOffice) { this.taxOffice = taxOffice; }

    /** Domain extension of this abstract class: INDIVIDUAL or CORPORATE. */
    public abstract String getTaxpayerCategory();

    /** Domain extension of this abstract class: the declared annual turnover. */
    public abstract BigDecimal getAnnualTurnover();

    @Override
    public boolean isActive() {
        return STATUS_ACTIVE.equalsIgnoreCase(taxpayerStatus);
    }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Validators.digits("TIN", tin, 9);
        Validators.notFuture("Registration date", registrationDate);
        Validators.before("Date of birth", getDateOfBirth(), "registration date", registrationDate);
        Validators.choice("Taxpayer status", taxpayerStatus, "ACTIVE", "INACTIVE", "SUSPENDED");
        Validators.text("District", district, 2, 60);
        Validators.text("Sector", sector, 2, 60);
        Validators.text("Tax office", taxOffice, 2, 60);
    }

    @Override
    public void printDetails() {
        super.printDetails();
        System.out.printf("  %-24s: %s%n", "TIN", tin);
        System.out.printf("  %-24s: %s%n", "Registration date", registrationDate);
        System.out.printf("  %-24s: %s%n", "Taxpayer status", taxpayerStatus);
        System.out.printf("  %-24s: %s%n", "District", district);
        System.out.printf("  %-24s: %s%n", "Sector", sector);
        System.out.printf("  %-24s: %s%n", "Tax office", taxOffice);
    }
}
