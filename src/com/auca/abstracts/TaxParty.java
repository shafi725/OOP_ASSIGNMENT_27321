package com.auca.abstracts;

import com.auca.exceptions.ValidationException;
import com.auca.interfaces.Identifiable;
import com.auca.interfaces.Validatable;
import com.auca.main.Validators;
import java.time.LocalDate;

/**
 * Level 1 abstract class: any person known to the tax administration.
 * Implements both interfaces; isActive() is left abstract for the subclasses.
 */
public abstract class TaxParty implements Identifiable, Validatable {
    private String partyId;
    private String firstName;
    private String lastName;
    private String email;
    private String phoneNumber;
    private LocalDate dateOfBirth;

    protected TaxParty(String partyId, String firstName, String lastName, String email,
                       String phoneNumber, LocalDate dateOfBirth) {
        this.partyId = partyId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.dateOfBirth = dateOfBirth;
    }

    public String getPartyId() { return partyId; }
    public String getFirstName() { return firstName; }
    public String getLastName() { return lastName; }
    public String getEmail() { return email; }
    public String getPhoneNumber() { return phoneNumber; }
    public LocalDate getDateOfBirth() { return dateOfBirth; }

    public void setFirstName(String firstName) { this.firstName = firstName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public void setEmail(String email) { this.email = email; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
    public void setDateOfBirth(LocalDate dateOfBirth) { this.dateOfBirth = dateOfBirth; }

    /**
     * Domain extension of this abstract class (not part of the two interfaces):
     * a short role description, implemented differently by every concrete subclass.
     */
    public abstract String getRoleDescription();

    @Override
    public String getId() {
        return partyId;
    }

    @Override
    public String getDisplayName() {
        return firstName + " " + lastName;
    }

    @Override
    public void validate() throws ValidationException {
        Validators.id("Party ID", partyId, 4, 30);
        Validators.personName("First name", firstName);
        Validators.personName("Last name", lastName);
        Validators.email(email);
        Validators.phone(phoneNumber);
        Validators.birthDate("Date of birth", dateOfBirth);
    }

    @Override
    public void printDetails() {
        System.out.printf("  %-24s: %s%n", "Party ID", partyId);
        System.out.printf("  %-24s: %s%n", "First name", firstName);
        System.out.printf("  %-24s: %s%n", "Last name", lastName);
        System.out.printf("  %-24s: %s%n", "Email", email);
        System.out.printf("  %-24s: %s%n", "Phone number", phoneNumber);
        System.out.printf("  %-24s: %s%n", "Date of birth", dateOfBirth);
    }

    @Override
    public String getSummary() {
        return partyId + " | " + getDisplayName() + " | " + getRoleDescription();
    }
}
