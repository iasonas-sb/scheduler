package com.example.schedule.demo;

import java.util.List;

public class ScheduleDto {
    private String day;         // π.χ. "Δευτέρα"
    private String shiftType;   // π.χ. "Πρωί"
    private List<String> employees; // Λίστα με τα usernames των ατόμων της βάρδιας

    public ScheduleDto() {}

    // Getters & Setters
    public String getDay() { return day; }
    public void setDay(String day) { this.day = day; }

    public String getShiftType() { return shiftType; }
    public void setShiftType(String shiftType) { this.shiftType = shiftType; }

    public List<String> getEmployees() { return employees; }
    public void setEmployees(List<String> employees) { this.employees = employees; }
}