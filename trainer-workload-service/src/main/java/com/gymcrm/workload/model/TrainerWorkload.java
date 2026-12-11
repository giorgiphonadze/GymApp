package com.gymcrm.workload.model;

import java.util.Map;
import java.util.TreeMap;

public class TrainerWorkload {
    private final String username;
    private String firstName;
    private String lastName;
    private boolean active;
    private final Map<Integer, Map<Integer, Long>> minutesByYearAndMonth = new TreeMap<>();

    public TrainerWorkload(String username) {
        this.username = username;
    }

    public synchronized void updateProfile(String firstName, String lastName, boolean active) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.active = active;
    }

    public synchronized long adjustMinutes(int year, int month, long deltaMinutes) {
        Map<Integer, Long> months = minutesByYearAndMonth.computeIfAbsent(year, y -> new TreeMap<>());
        long updated = Math.max(0, months.getOrDefault(month, 0L) + deltaMinutes);
        if (updated == 0) {
            months.remove(month);
        } else {
            months.put(month, updated);
        }
        if (months.isEmpty()) {
            minutesByYearAndMonth.remove(year);
        }
        return updated;
    }

    public synchronized Map<Integer, Map<Integer, Long>> snapshot() {
        Map<Integer, Map<Integer, Long>> copy = new TreeMap<>();
        minutesByYearAndMonth.forEach((year, months) -> copy.put(year, new TreeMap<>(months)));
        return copy;
    }

    public String getUsername() {
        return username;
    }

    public synchronized String getFirstName() {
        return firstName;
    }

    public synchronized String getLastName() {
        return lastName;
    }

    public synchronized boolean isActive() {
        return active;
    }
}

