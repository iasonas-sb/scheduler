package com.example.schedule.demo;

import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api")
public class ScheduleController {

    private final EmployeeRepository employeeRepository;
    private final ScheduleEngine scheduleEngine;

    public ScheduleController(EmployeeRepository employeeRepository, ScheduleEngine scheduleEngine) {
        this.employeeRepository = employeeRepository;
        this.scheduleEngine = scheduleEngine;
    }

    @GetMapping("/employees")
    public List<Employee> getAllEmployees() {
        return employeeRepository.findAll();
    }

    @PostMapping("/employees")
    public Employee addEmployee(@RequestBody Employee employee) {
        if (employee.getStrictBlacklist() == null) employee.setStrictBlacklist(new java.util.HashSet<>());
        if (employee.getLightBlacklist() == null) employee.setLightBlacklist(new java.util.HashSet<>());
        return employeeRepository.save(employee);
    }

    // Διαγραφή Υπαλλήλου
    @Transactional
    @DeleteMapping("/employees/{username}")
    public void deleteEmployee(@PathVariable String username) {
        Optional<Employee> emp = employeeRepository.findByUsername(username);
        emp.ifPresent(employeeRepository::delete);
    }

    // Καθαρισμός όλων των ρυθμίσεων ενός υπαλλήλου (reset στις default τιμές)
    @Transactional
    @DeleteMapping("/employees/{username}/settings")
    public Employee clearSettings(@PathVariable String username) {
        Optional<Employee> optEmp = employeeRepository.findByUsername(username);
        if (optEmp.isPresent()) {
            Employee emp = optEmp.get();
            emp.setPriorityRank(1);
            emp.setAcceptsOvertime(false);
            emp.getStrictBlacklist().clear();
            emp.getLightBlacklist().clear();
            emp.getUnavailableDays().clear();
            emp.getPreferredShifts().clear();
            emp.getMustShifts().clear();
            return employeeRepository.save(emp);
        }
        throw new RuntimeException("User not found: " + username);
    }

    @PutMapping("/employees/{username}/settings")
    public Employee updateSettings(@PathVariable String username, @RequestBody Employee updateReq) {
        Optional<Employee> optEmp = employeeRepository.findByUsername(username);
        if (optEmp.isPresent()) {
            Employee emp = optEmp.get();

            emp.setAcceptsOvertime(updateReq.isAcceptsOvertime());
            emp.setPriorityRank(updateReq.getPriorityRank());

            emp.getStrictBlacklist().clear();
            if (updateReq.getStrictBlacklist() != null) emp.getStrictBlacklist().addAll(updateReq.getStrictBlacklist());

            emp.getLightBlacklist().clear();
            if (updateReq.getLightBlacklist() != null) emp.getLightBlacklist().addAll(updateReq.getLightBlacklist());

            emp.getUnavailableDays().clear();
            if (updateReq.getUnavailableDays() != null) emp.getUnavailableDays().addAll(updateReq.getUnavailableDays());

            emp.getPreferredShifts().clear();
            if (updateReq.getPreferredShifts() != null) emp.getPreferredShifts().addAll(updateReq.getPreferredShifts());

            emp.getMustShifts().clear();
            if (updateReq.getMustShifts() != null) emp.getMustShifts().addAll(updateReq.getMustShifts());

            return employeeRepository.save(emp);
        }
        throw new RuntimeException("User not found: " + username);
    }

    @PostMapping("/generate")
    public List<ScheduleDto> generateSchedule(@RequestBody Map<String, Integer> shiftRequirements) {
        List<Employee> allEmployees = employeeRepository.findAll();
        return scheduleEngine.createSchedule(allEmployees, shiftRequirements);
    }
}
