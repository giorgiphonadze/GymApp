package com.gymcrm.messaging;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "gym.messaging.workload")
public record WorkloadMessagingProperties(@NotBlank String queue) {
}
