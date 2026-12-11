package com.gymcrm.workload.messaging;

import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.model.ActionType;
import com.gymcrm.workload.service.TrainerWorkloadService;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadListenerTest {
    private static final String MESSAGE_ID = "ID:msg-1";
    private static final WorkloadUpdateRequest VALID = new WorkloadUpdateRequest(
            "Jane.Doe", "Jane", "Doe", true, LocalDate.of(2026, 3, 5), 60, ActionType.ADD);

    @Mock
    private TrainerWorkloadService service;
    @Mock
    private DeadLetterPublisher deadLetterPublisher;

    private ValidatorFactory validatorFactory;
    private TrainerWorkloadListener listener;

    @BeforeEach
    void setUp() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
        listener = new TrainerWorkloadListener(service, validatorFactory.getValidator(), deadLetterPublisher);
    }

    @AfterEach
    void tearDown() {
        validatorFactory.close();
    }

    @Test
    void validMessageUpdatesWorkload() {
        listener.onWorkloadUpdate(VALID, MESSAGE_ID, false);

        verify(service).update(VALID);
        verify(deadLetterPublisher, never()).publish(any(), anyString(), anyString());
    }

    @Test
    void redeliveredValidMessageIsProcessedAgain() {
        listener.onWorkloadUpdate(VALID, MESSAGE_ID, true);

        verify(service).update(VALID);
    }

    @Test
    void messageWithMissingInformationIsMovedToDeadLetterQueue() {
        WorkloadUpdateRequest invalid = new WorkloadUpdateRequest("Jane.Doe", "Jane", "Doe", true, null, 60, null);

        listener.onWorkloadUpdate(invalid, MESSAGE_ID, false);

        verify(deadLetterPublisher).publish(invalid, MESSAGE_ID,
                "actionType: Action type is required; trainingDate: Training date is required");
        verify(service, never()).update(any());
    }

    @Test
    void nonPositiveDurationIsMovedToDeadLetterQueue() {
        WorkloadUpdateRequest invalid = new WorkloadUpdateRequest(
                "Jane.Doe", "Jane", "Doe", true, LocalDate.of(2026, 3, 5), 0, ActionType.ADD);

        listener.onWorkloadUpdate(invalid, MESSAGE_ID, false);

        verify(deadLetterPublisher).publish(invalid, MESSAGE_ID, "trainingDurationMinutes: Training duration must be positive");
        verify(service, never()).update(any());
    }

    @Test
    void processingFailureIsPropagatedSoTheBrokerRedeliversTheMessage() {
        doThrow(new IllegalStateException("storage unavailable")).when(service).update(VALID);

        assertThrows(IllegalStateException.class, () -> listener.onWorkloadUpdate(VALID, MESSAGE_ID, false));
        verify(deadLetterPublisher, never()).publish(any(), anyString(), anyString());
    }
}
