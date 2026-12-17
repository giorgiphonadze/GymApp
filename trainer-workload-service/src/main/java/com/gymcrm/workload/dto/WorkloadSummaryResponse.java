package com.gymcrm.workload.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gymcrm.workload.model.MonthSummary;
import com.gymcrm.workload.model.TrainerWorkload;
import com.gymcrm.workload.model.YearSummary;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Schema(description = "Training minutes of a trainer grouped by year and month")
public record WorkloadSummaryResponse(
        String trainerUsername,
        String trainerFirstName,
        String trainerLastName,
        @JsonProperty("isActive") boolean isActive,
        Map<Integer, Map<Integer, Long>> minutesByYearAndMonth) {

    public static WorkloadSummaryResponse from(TrainerWorkload workload) {
        Map<Integer, Map<Integer, Long>> minutes = workload.getYears().stream()
                .collect(Collectors.toMap(YearSummary::getYear, WorkloadSummaryResponse::minutesByMonth,
                        (first, second) -> first, TreeMap::new));
        return new WorkloadSummaryResponse(workload.getTrainerUsername(), workload.getTrainerFirstName(),
                workload.getTrainerLastName(), Boolean.TRUE.equals(workload.getTrainerStatus()), minutes);
    }

    private static Map<Integer, Long> minutesByMonth(YearSummary year) {
        return year.getMonths().stream()
                .collect(Collectors.toMap(MonthSummary::getMonth, MonthSummary::getTrainingsSummaryDuration,
                        Long::sum, TreeMap::new));
    }
}
