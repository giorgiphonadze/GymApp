package com.gymcrm.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;

import java.time.Duration;
import java.time.LocalDate;

public record TrainerWorkloadRequest(
        String trainerUsername,
        String trainerFirstName,
        String trainerLastName,
        @JsonProperty("isActive") boolean isActive,
        LocalDate trainingDate,
        @JsonProperty("trainingDurationMinutes")
        @JsonSerialize(using = DurationMinutesJson.Serializer.class)
        @JsonDeserialize(using = DurationMinutesJson.Deserializer.class)
        Duration trainingDuration,
        ActionType actionType) {

    public enum ActionType {
        ADD, DELETE
    }
}

