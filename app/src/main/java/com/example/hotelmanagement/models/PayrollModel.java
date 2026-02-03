package com.example.hotelmanagement.models;

import java.util.HashMap;
import java.util.Map;

public class PayrollModel {
    private String id;
    private String staffId;
    private String staffName;
    private String month; // Format: YYYY-MM (e.g., 2023-06)
    private double baseSalary;
    private double overtime;
    private double bonus;
    private double deductions;
    private double tax;
    private double netSalary;
    private String paymentMethod; // BANK, CASH, OTHER
    private String paymentDate; // YYYY-MM-DD format
    private String paymentStatus; // PENDING, PAID, CANCELLED
    private String paymentReference; // Bank reference etc.
    private String notes;
    private long generatedTimestamp;
    private long paidTimestamp;
    private Map<String, Integer> attendanceSummary; // Summary of attendance (present, absent, late days)
    
    // Default constructor required for Firebase
    public PayrollModel() {
    }
    
    // Constructor for generating new payroll
    public PayrollModel(String staffId, String staffName, String month, double baseSalary) {
        this.staffId = staffId;
        this.staffName = staffName;
        this.month = month;
        this.baseSalary = baseSalary;
        this.overtime = 0;
        this.bonus = 0;
        this.deductions = 0;
        this.tax = baseSalary * 0.1; // 10% tax as default
        this.netSalary = baseSalary - tax;
        this.paymentStatus = "PENDING";
        this.generatedTimestamp = System.currentTimeMillis();
        this.attendanceSummary = new HashMap<>();
    }
    
    // Constructor with all fields
    public PayrollModel(String id, String staffId, String staffName, String month, 
                       double baseSalary, double overtime, double bonus, double deductions, 
                       double tax, double netSalary, String paymentMethod, String paymentDate,
                       String paymentStatus, String paymentReference, String notes,
                       long generatedTimestamp, long paidTimestamp) {
        this.id = id;
        this.staffId = staffId;
        this.staffName = staffName;
        this.month = month;
        this.baseSalary = baseSalary;
        this.overtime = overtime;
        this.bonus = bonus;
        this.deductions = deductions;
        this.tax = tax;
        this.netSalary = netSalary;
        this.paymentMethod = paymentMethod;
        this.paymentDate = paymentDate;
        this.paymentStatus = paymentStatus;
        this.paymentReference = paymentReference;
        this.notes = notes;
        this.generatedTimestamp = generatedTimestamp;
        this.paidTimestamp = paidTimestamp;
        this.attendanceSummary = new HashMap<>();
    }
    
    // Constructor specifically for PayrollFragment
    public PayrollModel(String staffId, String staffName, String month, 
                       double baseSalary, double bonus, double deductions, 
                       double netSalary, Map<String, Integer> attendanceSummary) {
        this.staffId = staffId;
        this.staffName = staffName;
        this.month = month;
        this.baseSalary = baseSalary;
        this.bonus = bonus;
        this.deductions = deductions;
        this.netSalary = netSalary;
        this.attendanceSummary = attendanceSummary;
        this.overtime = 0;
        this.tax = 0; // Tax is already considered in netSalary
        this.paymentStatus = "PENDING";
        this.generatedTimestamp = System.currentTimeMillis();
    }
    
    // Calculate net salary
    public void calculateNetSalary() {
        this.netSalary = baseSalary + overtime + bonus - deductions - tax;
    }
    
    // Convert to Map for Firebase
    public Map<String, Object> toMap() {
        HashMap<String, Object> result = new HashMap<>();
        result.put("staffId", staffId);
        result.put("staffName", staffName);
        result.put("month", month);
        result.put("baseSalary", baseSalary);
        result.put("overtime", overtime);
        result.put("bonus", bonus);
        result.put("deductions", deductions);
        result.put("tax", tax);
        result.put("netSalary", netSalary);
        result.put("paymentMethod", paymentMethod);
        result.put("paymentDate", paymentDate);
        result.put("paymentStatus", paymentStatus);
        result.put("paymentReference", paymentReference);
        result.put("notes", notes);
        result.put("generatedTimestamp", generatedTimestamp);
        result.put("paidTimestamp", paidTimestamp);
        result.put("attendanceSummary", attendanceSummary);
        return result;
    }
    
    // Getters and Setters
    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }
    
    public String getStaffId() {
        return staffId;
    }
    
    public void setStaffId(String staffId) {
        this.staffId = staffId;
    }
    
    public String getStaffName() {
        return staffName;
    }
    
    public void setStaffName(String staffName) {
        this.staffName = staffName;
    }
    
    public String getMonth() {
        return month;
    }
    
    public void setMonth(String month) {
        this.month = month;
    }
    
    public double getBaseSalary() {
        return baseSalary;
    }
    
    public void setBaseSalary(double baseSalary) {
        this.baseSalary = baseSalary;
    }
    
    public double getOvertime() {
        return overtime;
    }
    
    public void setOvertime(double overtime) {
        this.overtime = overtime;
    }
    
    public double getBonus() {
        return bonus;
    }
    
    public void setBonus(double bonus) {
        this.bonus = bonus;
    }
    
    public double getDeductions() {
        return deductions;
    }
    
    public void setDeductions(double deductions) {
        this.deductions = deductions;
    }
    
    public double getTax() {
        return tax;
    }
    
    public void setTax(double tax) {
        this.tax = tax;
    }
    
    public double getNetSalary() {
        return netSalary;
    }
    
    public void setNetSalary(double netSalary) {
        this.netSalary = netSalary;
    }
    
    public String getPaymentMethod() {
        return paymentMethod;
    }
    
    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }
    
    public String getPaymentDate() {
        return paymentDate;
    }
    
    public void setPaymentDate(String paymentDate) {
        this.paymentDate = paymentDate;
    }
    
    public String getPaymentStatus() {
        return paymentStatus;
    }
    
    public void setPaymentStatus(String paymentStatus) {
        this.paymentStatus = paymentStatus;
    }
    
    public String getPaymentReference() {
        return paymentReference;
    }
    
    public void setPaymentReference(String paymentReference) {
        this.paymentReference = paymentReference;
    }
    
    public String getNotes() {
        return notes;
    }
    
    public void setNotes(String notes) {
        this.notes = notes;
    }
    
    public long getGeneratedTimestamp() {
        return generatedTimestamp;
    }
    
    public void setGeneratedTimestamp(long generatedTimestamp) {
        this.generatedTimestamp = generatedTimestamp;
    }
    
    public long getPaidTimestamp() {
        return paidTimestamp;
    }
    
    public void setPaidTimestamp(long paidTimestamp) {
        this.paidTimestamp = paidTimestamp;
    }
    
    public Map<String, Integer> getAttendanceSummary() {
        return attendanceSummary;
    }
    
    public void setAttendanceSummary(Map<String, Integer> attendanceSummary) {
        this.attendanceSummary = attendanceSummary;
    }
} 