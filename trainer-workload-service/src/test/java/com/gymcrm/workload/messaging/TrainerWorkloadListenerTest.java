package com.gymcrm.workload.messaging;

import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.logging.TransactionContext;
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
import org.slf4j.MDC;

import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadListenerTest {
    private static final String MESSAGE_ID = "ID:msg-1";
    private static final String TRANSACTION_ID = "tx-123";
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

    private AtomicReference<String> recordTransactionIdSeenByService() {
        AtomicReference<String> seen = new AtomicReference<>();
        doAnswer(invocation -> {
            seen.set(MDC.get(TransactionContext.MDC_KEY));
            return null;
        }).when(service).update(VALID);
        return seen;
    }

    @Test
    void validMessageUpdatesWorkload() {
        listener.onWorkloadUpdate(VALID, MESSAGE_ID, false, TRANSACTION_ID);

        verify(service).update(VALID);
        verify(deadLetterPublisher, never()).publish(any(), anyString(), anyString());
    }

    @Test
    void transactionIdFromGymCrmIsUsedWhileProcessing() {
        AtomicReference<String> seen = recordTransactionIdSeenByService();

        listener.onWorkloadUpdate(VALID, MESSAGE_ID, false, TRANSACTION_ID);

        assertEquals(TRANSACTION_ID, seen.get());
        assertNull(MDC.get(TransactionContext.MDC_KEY));
    }

    @Test
    void transactionIdIsGeneratedWhenTheMessageHasNone() {
        AtomicReference<String> seen = recordTransactionIdSeenByService();

        listener.onWorkloadUpdate(VALID, MESSAGE_ID, false, null);

        assertDoesNotThrow(() -> UUID.fromString(seen.get()));
    }

    @Test
    void redeliveredValidMessageIsProcessedAgain() {
        listener.onWorkloadUpdate(VALID, MESSAGE_ID, true, TRANSACTION_ID);

        verify(service).update(VALID);
    }

    @Test
    void messageWithMissingInformationIsMovedToDeadLetterQueue() {
        WorkloadUpdateRequest invalid = new WorkloadUpdateRequest("Jane.Doe", "Jane", "Doe", true, null, 60, null);

        listener.onWorkloadUpdate(invalid, MESSAGE_ID, false, TRANSACTION_ID);

        verify(deadLetterPublisher).publish(invalid, MESSAGE_ID,
                "actionType: Action type is required; trainingDate: Training date is required");
        verify(service, never()).update(any());
    }

    @Test
    void nonPositiveDurationIsMovedToDeadLetterQueue() {
        WorkloadUpdateRequest invalid = new WorkloadUpdateRequest(
                "Jane.Doe", "Jane", "Doe", true, LocalDate.of(2026, 3, 5), 0, ActionType.ADD);

        listener.onWorkloadUpdate(invalid, MESSAGE_ID, false, TRANSACTION_ID);

        verify(deadLetterPublisher).publish(invalid, MESSAGE_ID, "trainingDurationMinutes: Training duration must be positive");
        verify(service, never()).update(any());
    }

    @Test
    void processingFailureIsPropagatedSoTheBrokerRedeliversTheMessage() {
        doThrow(new IllegalStateException("storage unavailable")).when(service).update(VALID);

        assertThrows(IllegalStateException.class,
                () -> listener.onWorkloadUpdate(VALID, MESSAGE_ID, false, TRANSACTION_ID));
        verify(deadLetterPublisher, never()).publish(any(), anyString(), anyString());
        assertNull(MDC.get(TransactionContext.MDC_KEY));
    }
}
