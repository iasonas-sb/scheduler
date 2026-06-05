package com.example.schedule.demo;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

@Entity
public class Employee {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @Column(unique = true, nullable = false)
    private String username;
    
    private boolean acceptsOvertime;
    private int priorityRank = 1;

    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> strictBlacklist = new HashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> lightBlacklist = new HashSet<>();

    // ΝΕΑ ΠΕΔΙΑ ΓΙΑ ΑΔΕΙΕΣ & REQUESTS
    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> unavailableDays = new HashSet<>(); // π.χ. "Δευτέρα"

    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> preferredShifts = new HashSet<>(); // π.χ. "Δευτέρα-Πρωί"

    @ElementCollection(fetch = FetchType.EAGER)
    private Set<String> mustShifts = new HashSet<>(); // π.χ. "Δευτέρα-Πρωί"

    public Employee() {}

    // Getters & Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public boolean isAcceptsOvertime() { return acceptsOvertime; }
    public void setAcceptsOvertime(boolean acceptsOvertime) { this.acceptsOvertime = acceptsOvertime; }
    public int getPriorityRank() { return priorityRank; }
    public void setPriorityRank(int priorityRank) { this.priorityRank = priorityRank; }
    
    public Set<String> getStrictBlacklist() { return strictBlacklist; }
    public void setStrictBlacklist(Set<String> strictBlacklist) { this.strictBlacklist = strictBlacklist; }
    public Set<String> getLightBlacklist() { return lightBlacklist; }
    public void setLightBlacklist(Set<String> lightBlacklist) { this.lightBlacklist = lightBlacklist; }
    
    public Set<String> getUnavailableDays() { return unavailableDays; }
    public void setUnavailableDays(Set<String> unavailableDays) { this.unavailableDays = unavailableDays; }
    
    public Set<String> getPreferredShifts() { return preferredShifts; }
    public void setPreferredShifts(Set<String> preferredShifts) { this.preferredShifts = preferredShifts; }
    
    public Set<String> getMustShifts() { return mustShifts; }
    public void setMustShifts(Set<String> mustShifts) { this.mustShifts = mustShifts; }
}