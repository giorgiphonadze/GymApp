package com.gymcrm.workload.messaging;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "gym.messaging.workload")
public record WorkloadMessagingProperties(@NotBlank String queue,
                                          @NotBlank String deadLetterQueue,
                                          @Valid @NotNull Redelivery redelivery) {

    public record Redelivery(@PositiveOrZero int maxRedeliveries,
                             @NotNull Duration initialDelay,
                             @Positive double backOffMultiplier) {
    }
}
