package com.gymcrm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

public record TrainerWorkloadRequest(
        String trainerUsername,
        String trainerFirstName,
        String trainerLastName,
        @JsonProperty("isActive") boolean isActive,
        LocalDate trainingDate,
        long trainingDurationMinutes,
        ActionType actionType) {

    public enum ActionType {
        ADD, DELETE
    }
}

