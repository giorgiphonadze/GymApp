package com.gymcrm.workload.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.PositiveOrZero;

public class MonthSummary {
    @Min(1)
    @Max(12)
    private final int month;
    @PositiveOrZero
    private long trainingsSummaryDuration;

    public MonthSummary(int month, long trainingsSummaryDuration) {
        this.month = month;
        this.trainingsSummaryDuration = trainingsSummaryDuration;
    }

    public int getMonth() {
        return month;
    }

    public long getTrainingsSummaryDuration() {
        return trainingsSummaryDuration;
    }

    long addDuration(long deltaMinutes) {
        trainingsSummaryDuration = Math.max(0, trainingsSummaryDuration + deltaMinutes);
        return trainingsSummaryDuration;
    }
}
