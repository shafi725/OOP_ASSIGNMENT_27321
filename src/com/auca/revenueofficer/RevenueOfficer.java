package com.auca.revenueofficer;

import com.auca.abstracts.TaxParty;
import com.auca.exceptions.ValidationException;
import com.auca.main.Validators;
import java.math.BigDecimal;
import java.time.LocalDate;

/** Concrete class: a staff member of the revenue authority who may approve refunds and clearances. */
public class RevenueOfficer extends TaxParty {
    private String staffNumber;
    private String department;
    private String role;
    private LocalDate hireDate;
    private BigDecimal approvalLimit;
    private boolean active;

    public RevenueOfficer(String partyId, String firstName, String lastName, String email,
                          String phoneNumber, LocalDate dateOfBirth, String staffNumber,
                          String department, String role, LocalDate hireDate,
                          BigDecimal approvalLimit, boolean active) {
        super(partyId, firstName, lastName, email, phoneNumber, dateOfBirth);
        this.staffNumber = staffNumber;
        this.department = department;
        this.role = role;
        this.hireDate = hireDate;
        this.approvalLimit = approvalLimit;
        this.active = active;
    }

    public String getStaffNumber() { return staffNumber; }
    public String getDepartment() { return department; }
    public String getRole() { return role; }
    public LocalDate getHireDate() { return hireDate; }
    public BigDecimal getApprovalLimit() { return approvalLimit; }

    public void setDepartment(String department) { this.department = department; }
    public void setRole(String role) { this.role = role; }
    public void setHireDate(LocalDate hireDate) { this.hireDate = hireDate; }
    public void setApprovalLimit(BigDecimal approvalLimit) { this.approvalLimit = approvalLimit; }
    public void setActive(boolean active) { this.active = active; }

    /** Additional business operation (documented here): may this officer approve the given amount? */
    public boolean canApprove(BigDecimal amount) {
        return active && amount != null && amount.compareTo(approvalLimit) <= 0;
    }

    @Override
    public boolean isActive() {
        return active;
    }

    @Override
    public String getRoleDescription() {
        return "Revenue officer, " + role + " (" + department + ")";
    }

    @Override
    public String getDisplayName() {
        return "Officer " + getFirstName() + " " + getLastName() + " [" + staffNumber + "]";
    }

    @Override
    public void validate() throws ValidationException {
        super.validate();
        Validators.id("Staff number", staffNumber, 3, 20);
        Validators.text("Department", department, 2, 60);
        Validators.choice("Role", role, "OFFICER", "SENIOR_OFFICER", "SUPERVISOR", "MANAGER");
        Validators.notFuture("Hire date", hireDate);
        Validators.before("Date of birth", getDateOfBirth(), "hire date", hireDate);
        Validators.checkMoney("Approval limit", approvalLimit, false);
    }

    @Override
    public void printDetails() {
        System.out.println("  ---- REVENUE OFFICER ----");
        super.printDetails();
        System.out.printf("  %-24s: %s%n", "Staff number", staffNumber);
        System.out.printf("  %-24s: %s%n", "Department", department);
        System.out.printf("  %-24s: %s%n", "Role", role);
        System.out.printf("  %-24s: %s%n", "Hire date", hireDate);
        System.out.printf("  %-24s: %s%n", "Approval limit", approvalLimit.toPlainString());
        System.out.printf("  %-24s: %s%n", "Active", active ? "YES" : "NO");
    }

    @Override
    public String getSummary() {
        return "OFFICER | " + staffNumber + " | " + getFirstName() + " " + getLastName() + " | " + role
                + " | limit " + approvalLimit.toPlainString() + " | " + (active ? "ACTIVE" : "INACTIVE");
    }
}
