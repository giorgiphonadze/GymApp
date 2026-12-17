package com.gymcrm.workload.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.gymcrm.workload.model.ActionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDate;

@Schema(description = "A change of a trainer workload caused by adding or deleting a training")
public record WorkloadUpdateRequest(
        @NotBlank(message = "Trainer username is required") String trainerUsername,
        @NotBlank(message = "Trainer first name is required") String trainerFirstName,
        @NotBlank(message = "Trainer last name is required") String trainerLastName,
        @JsonProperty("isActive") boolean isActive,
        @NotNull(message = "Training date is required") LocalDate trainingDate,
        @Positive(message = "Training duration must be positive") long trainingDurationMinutes,
        @NotNull(message = "Action type is required") ActionType actionType) {
}

