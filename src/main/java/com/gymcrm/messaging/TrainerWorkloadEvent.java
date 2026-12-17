package com.gymcrm.messaging;

import com.gymcrm.dto.TrainerWorkloadRequest;

public record TrainerWorkloadEvent(TrainerWorkloadRequest request, String transactionId) {
}
