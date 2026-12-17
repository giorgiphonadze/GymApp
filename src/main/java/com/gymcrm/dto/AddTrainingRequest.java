package com.gymcrm.dto;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.validator.constraints.time.DurationMin;

import java.time.Duration;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AddTrainingRequest {
    @NotBlank(message = "Trainee username is required")
    private String traineeUsername;
    @NotBlank(message = "Trainer username is required")
    private String trainerUsername;
    @NotBlank(message = "Training name is required")
    private String trainingName;
    @NotNull(message = "Training date is required")
    private LocalDate trainingDate;
    @NotNull(message = "Training duration is required")
    @DurationMin(minutes = 1, message = "Training duration must be positive")
    @JsonSerialize(using = DurationMinutesJson.Serializer.class)
    @JsonDeserialize(using = DurationMinutesJson.Deserializer.class)
    private Duration trainingDuration;
}
