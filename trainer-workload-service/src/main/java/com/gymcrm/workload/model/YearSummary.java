package com.gymcrm.workload.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class YearSummary {
    @Positive
    private final int year;
    @Valid
    @NotNull
    private final List<MonthSummary> months;

    public YearSummary(int year, List<MonthSummary> months) {
        this.year = year;
        this.months = months == null ? new ArrayList<>() : new ArrayList<>(months);
    }

    public int getYear() {
        return year;
    }

    public List<MonthSummary> getMonths() {
        return Collections.unmodifiableList(months);
    }

    public Optional<MonthSummary> findMonth(int month) {
        return months.stream().filter(summary -> summary.getMonth() == month).findFirst();
    }

    long addDuration(int month, long deltaMinutes) {
        MonthSummary summary = findMonth(month).orElseGet(() -> {
            MonthSummary created = new MonthSummary(month, 0);
            months.add(created);
            return created;
        });
        long total = summary.addDuration(deltaMinutes);
        if (total == 0) {
            months.remove(summary);
        }
        return total;
    }

    boolean isEmpty() {
        return months.isEmpty();
    }
}
