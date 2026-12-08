package com.gymcrm.workload.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(description = "Training minutes of a trainer grouped by year and month")
public record WorkloadSummaryResponse(
        String trainerUsername,
        String trainerFirstName,
        String trainerLastName,
        @JsonProperty("isActive") boolean isActive,
        Map<Integer, Map<Integer, Long>> minutesByYearAndMonth) {
}

