package com.example.hotelmanagement.models;

public class MonthlyAttendanceSummary {
    private String staffId;
    private String staffName;
    private int presentDays;
    private int absentDays;
    private int missingDays;
    private int totalWorkingHours;
    
    public MonthlyAttendanceSummary(String staffId, String staffName, int presentDays, 
                                   int absentDays, int missingDays, int totalWorkingHours) {
        this.staffId = staffId;
        this.staffName = staffName;
        this.presentDays = presentDays;
        this.absentDays = absentDays;
        this.missingDays = missingDays;
        this.totalWorkingHours = totalWorkingHours;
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

    public int getPresentDays() {
        return presentDays;
    }

    public void setPresentDays(int presentDays) {
        this.presentDays = presentDays;
    }

    public int getAbsentDays() {
        return absentDays;
    }

    public void setAbsentDays(int absentDays) {
        this.absentDays = absentDays;
    }

    public int getMissingDays() {
        return missingDays;
    }

    public void setMissingDays(int missingDays) {
        this.missingDays = missingDays;
    }

    public int getTotalWorkingHours() {
        return totalWorkingHours;
    }

    public void setTotalWorkingHours(int totalWorkingHours) {
        this.totalWorkingHours = totalWorkingHours;
    }
    
    public float getAttendancePercentage() {
        int totalWorkDays = presentDays + absentDays;
        if (totalWorkDays == 0) return 0;
        return (float) presentDays / totalWorkDays * 100;
    }
} 