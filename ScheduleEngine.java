package com.example.schedule.demo;

import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class ScheduleEngine {

    // Κανονικό όριο ωρών (πάνω από αυτό = υπερωρία)
    private static final double NORMAL_WEEKLY_HOURS = 37.5;

    // Διάρκεια κάθε τύπου βάρδιας σε ώρες
    private double getShiftHours(String shiftType) {
        switch (shiftType) {
            case "Πρωί":     return 6.25;
            case "Απόγευμα": return 6.25;
            case "Βράδυ":    return 12.25;
            default:         return 6.25;
        }
    }

    public boolean isStrictlyCompatible(Employee candidate, List<Employee> currentShiftEmployees) {
        for (Employee assigned : currentShiftEmployees) {
            if (candidate.getStrictBlacklist().contains(assigned.getUsername()) ||
                assigned.getStrictBlacklist().contains(candidate.getUsername())) {
                return false;
            }
        }
        return true;
    }

    public List<ScheduleDto> createSchedule(List<Employee> employees, Map<String, Integer> shiftReqs) {
        // Counter ωρών για όλους τους υπαλλήλους
        Map<String, Double> weeklyHours = new java.util.HashMap<>();
        for (Employee e : employees) weeklyHours.put(e.getUsername(), 0.0);

        String[] days = {"Δευτέρα", "Τρίτη", "Τετάρτη", "Πέμπτη", "Παρασκευή", "Σάββατο", "Κυριακή"};
        String[] shifts = {"Πρωί", "Απόγευμα", "Βράδυ"};

        // Κρατάμε ποιοι έχουν ανατεθεί σε κάθε βάρδια (με σειρά), ώστε μετά
        // να κάνουμε 2ο πέρασμα (υπερωρίες) στις ελλιπείς βάρδιες.
        // Map<shiftKey, List<Employee>>
        Map<String, List<Employee>> assignments = new java.util.LinkedHashMap<>();
        Map<String, Integer> required = new java.util.HashMap<>();

        // -------- ΠΕΡΑΣΜΑ 1: ΚΑΝΟΝΙΚΕΣ ΩΡΕΣ (κανείς δεν ξεπερνά τις 37.5) --------
        for (String day : days) {
            for (String shiftType : shifts) {
                String shiftKey = day + "-" + shiftType;
                int requiredPeople = shiftReqs.getOrDefault(shiftKey, 2);
                double shiftHours = getShiftHours(shiftType);

                required.put(shiftKey, requiredPeople);
                List<Employee> currentShiftEmployees = new ArrayList<>();
                assignments.put(shiftKey, currentShiftEmployees);

                final String currentDay = day;
                List<Employee> candidates = employees.stream()
                    .filter(e -> e.getUnavailableDays() == null || !e.getUnavailableDays().contains(currentDay))
                    // Μόνο όσοι ΧΩΡΑΝΕ τη βάρδια χωρίς να ξεπεράσουν το κανονικό όριο
                    .filter(e -> weeklyHours.get(e.getUsername()) + shiftHours <= NORMAL_WEEKLY_HOURS)
                    .collect(Collectors.toList());

                sortByPreference(candidates, shiftKey, weeklyHours);

                fillShift(currentShiftEmployees, candidates, requiredPeople, shiftHours, weeklyHours);
            }
        }

        // -------- ΠΕΡΑΣΜΑ 2: ΥΠΕΡΩΡΙΕΣ (μόνο για όσες θέσεις έμειναν κενές) --------
        // Μόνο υπάλληλοι με acceptsOvertime, και πάντα σε αυτόν με τις ΛΙΓΟΤΕΡΕΣ ώρες
        // ώστε η υπερωρία να μοιράζεται δίκαια και να μη φορτώνεται ένας.
        for (String day : days) {
            for (String shiftType : shifts) {
                String shiftKey = day + "-" + shiftType;
                int requiredPeople = required.get(shiftKey);
                double shiftHours = getShiftHours(shiftType);
                List<Employee> currentShiftEmployees = assignments.get(shiftKey);

                if (currentShiftEmployees.size() >= requiredPeople) continue; // ήδη γεμάτη

                final String currentDay = day;
                List<Employee> overtimeCandidates = employees.stream()
                    .filter(Employee::isAcceptsOvertime)
                    .filter(e -> e.getUnavailableDays() == null || !e.getUnavailableDays().contains(currentDay))
                    // δεν είναι ήδη μέσα στη βάρδια
                    .filter(e -> currentShiftEmployees.stream()
                            .noneMatch(a -> a.getUsername().equals(e.getUsername())))
                    .collect(Collectors.toList());

                // Δίκαιη μοιρασιά: πρώτα όποιος έχει τις λιγότερες συνολικές ώρες.
                // Σπάμε ισοπαλίες με MUST/preferred για τη βάρδια.
                overtimeCandidates.sort(
                    Comparator.<Employee>comparingDouble(e -> weeklyHours.get(e.getUsername()))
                        .thenComparing(e -> {
                            boolean must = e.getMustShifts() != null && e.getMustShifts().contains(shiftKey);
                            boolean pref = e.getPreferredShifts() != null && e.getPreferredShifts().contains(shiftKey);
                            return must ? 0 : (pref ? 1 : 2);
                        })
                );

                fillShift(currentShiftEmployees, overtimeCandidates, requiredPeople, shiftHours, weeklyHours);
            }
        }

        // -------- Δημιουργία αποτελέσματος (DTOs) --------
        List<ScheduleDto> finalSchedule = new ArrayList<>();
        for (String day : days) {
            for (String shiftType : shifts) {
                String shiftKey = day + "-" + shiftType;
                ScheduleDto dto = new ScheduleDto();
                dto.setDay(day);
                dto.setShiftType(shiftType);
                dto.setEmployees(assignments.get(shiftKey).stream()
                        .map(Employee::getUsername)
                        .collect(Collectors.toList()));
                finalSchedule.add(dto);
            }
        }
        return finalSchedule;
    }

    // Ταξινόμηση κατά: MUST -> preferred -> priorityRank -> λιγότερες ώρες
    private void sortByPreference(List<Employee> candidates, String shiftKey, Map<String, Double> weeklyHours) {
        candidates.sort((e1, e2) -> {
            boolean must1 = e1.getMustShifts() != null && e1.getMustShifts().contains(shiftKey);
            boolean must2 = e2.getMustShifts() != null && e2.getMustShifts().contains(shiftKey);
            if (must1 != must2) return must1 ? -1 : 1;

            boolean pref1 = e1.getPreferredShifts() != null && e1.getPreferredShifts().contains(shiftKey);
            boolean pref2 = e2.getPreferredShifts() != null && e2.getPreferredShifts().contains(shiftKey);
            if (pref1 != pref2) return pref1 ? -1 : 1;

            if (e1.getPriorityRank() != e2.getPriorityRank()) {
                return Integer.compare(e2.getPriorityRank(), e1.getPriorityRank());
            }

            return Double.compare(weeklyHours.get(e1.getUsername()), weeklyHours.get(e2.getUsername()));
        });
    }

    // Γεμίζει μια βάρδια από λίστα υποψηφίων, σεβόμενη blacklist & χωρητικότητα
    private void fillShift(List<Employee> currentShiftEmployees, List<Employee> candidates,
                           int requiredPeople, double shiftHours, Map<String, Double> weeklyHours) {
        for (Employee candidate : candidates) {
            if (currentShiftEmployees.size() >= requiredPeople) break;
            if (isStrictlyCompatible(candidate, currentShiftEmployees)) {
                currentShiftEmployees.add(candidate);
                weeklyHours.put(candidate.getUsername(),
                        weeklyHours.get(candidate.getUsername()) + shiftHours);
            }
        }
    }
}
