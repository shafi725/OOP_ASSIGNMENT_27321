package com.auca.corporatetaxpayer;

import com.auca.abstracts.RegisteredTaxpayer;
import com.auca.exceptions.ValidationException;
import com.auca.main.Validators;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Concrete class: a company registered as a taxpayer. The inherited first name,
 * last name and date of birth describe the company's contact person.
 */
public class CorporateTaxpayer extends RegisteredTaxpayer {
    private String companyRegistrationNo;
    private String legalName;
    private LocalDate incorporationDate;
    private String businessSector;
    private String authorizedRepresentative;
    private BigDecimal annualTurnover;

    public CorporateTaxpayer(String partyId, String firstName, String lastName, String email,
                             String phoneNumber, LocalDate dateOfBirth, String tin,
                             LocalDate registrationDate, String taxpayerStatus, String district,
                             String sector, String taxOffice, String companyRegistrationNo,
                             String legalName, LocalDate incorporationDate, String businessSector,
                             String authorizedRepresentative, BigDecimal annualTurnover) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth, tin, registrationDate,
                taxpayerStatus, district, sector, taxOffice);
        this.companyRegistrationNo = companyRegistrationNo;
        this.legalName = legalName;
        this.incorporationDate = incorporationDate;
        this.businessSector = businessSector;
        this.authorizedRepresentative = authorizedRepresentative;
        this.annualTurnover = annualTurnover;
    }

    public String getCompanyRegistrationNo() { return companyRegistrationNo; }
    public String getLegalName() { return legalName; }
    public LocalDate getIncorporationDate() { return incorporationDate; }
    public String getBusinessSector() { return businessSector; }
    public String getAuthorizedRepresentative() { return authorizedRepresentative; }

    public void setLegalName(String legalName) { this.legalName = legalName; }
    public void setBusinessSector(String businessSector) { this.businessSector = businessSector; }
    public void setAuthorizedRepresentative(String authorizedRepresentative) { this.authorizedRepresentative = authorizedRepresentative; }
    public void setAnnualTurnover(BigDecimal annualTurnover) { this.annualTurnover = annualTurnover; }

    @Override
    public BigDecimal getAnnualTurnover() {
        return annualTurnover;
    }

    @Override
    public String getTaxpayerCategory() {
        return "CORPORATE";
    }

    @Override
    public String getRoleDescription() {
        return "Corporate taxpayer in sector " + businessSector;
    }

    @Override
    public String getDisplayName() {
        return legalName + " [TIN " + getTin() + "]";
    }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Validators.companyNo(companyRegistrationNo);
        Validators.text("Legal name", legalName, 3, 120);
        Validators.notFuture("Incorporation date", incorporationDate);
        Validators.before("Incorporation date", incorporationDate, "registration date", getRegistrationDate());
        Validators.text("Business sector", businessSector, 2, 60);
        Validators.text("Authorized representative", authorizedRepresentative, 2, 60);
        Validators.checkMoney("Annual turnover", annualTurnover, false);
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- CORPORATE TAXPAYER ----");
        super.printDetails();
        System.out.printf("  %-24s: %s%n", "Company registration no", companyRegistrationNo);
        System.out.printf("  %-24s: %s%n", "Legal name", legalName);
        System.out.printf("  %-24s: %s%n", "Incorporation date", incorporationDate);
        System.out.printf("  %-24s: %s%n", "Business sector", businessSector);
        System.out.printf("  %-24s: %s%n", "Authorized representative", authorizedRepresentative);
        System.out.printf("  %-24s: %s%n", "Annual turnover", annualTurnover.toPlainString());
    }

    @Override
    public String getSummary() {
        return "CORPORATE | TIN " + getTin() + " | " + legalName + " | " + getTaxpayerStatus()
                + " | turnover " + annualTurnover.toPlainString();
    }
}
