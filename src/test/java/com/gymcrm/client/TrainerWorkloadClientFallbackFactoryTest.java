package com.gymcrm.client;

import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.dto.TrainerWorkloadRequest.ActionType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

class TrainerWorkloadClientFallbackFactoryTest {

    @Test
    void fallbackSwallowsFailureSoCallersAreNotInterrupted() {
        TrainerWorkloadClient fallback = new TrainerWorkloadClientFallbackFactory()
                .create(new IllegalStateException("service down"));
        TrainerWorkloadRequest request = new TrainerWorkloadRequest("Jane.Doe", "Jane", "Doe", true,
                LocalDate.now(), 60, ActionType.ADD);

        assertDoesNotThrow(() -> fallback.updateWorkload(request));
    }
}

