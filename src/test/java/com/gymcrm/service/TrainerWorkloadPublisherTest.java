package com.gymcrm.service;

import com.gymcrm.domain.Trainer;
import com.gymcrm.domain.Training;
import com.gymcrm.domain.TrainingType;
import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.dto.TrainerWorkloadRequest.ActionType;
import com.gymcrm.logging.TransactionContext;
import com.gymcrm.messaging.TrainerWorkloadEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadPublisherTest {

    @Mock
    private ApplicationEventPublisher eventPublisher;
    @InjectMocks
    private TrainerWorkloadPublisher publisher;

    private Training training() {
        Trainer trainer = new Trainer("Jane", "Doe", TrainingType.YOGA);
        trainer.setUsername("Jane.Doe");
        trainer.setActive(true);
        return new Training(trainer, null, "Morning", TrainingType.YOGA, LocalDate.of(2026, 3, 5), Duration.ofMinutes(90));
    }

    @Test
    void addedTrainingIsPublishedWithAddAction() {
        publisher.trainingAdded(training());

        ArgumentCaptor<TrainerWorkloadEvent> captor = ArgumentCaptor.forClass(TrainerWorkloadEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        TrainerWorkloadRequest request = captor.getValue().request();
        assertEquals(ActionType.ADD, request.actionType());
        assertEquals("Jane.Doe", request.trainerUsername());
        assertEquals("Jane", request.trainerFirstName());
        assertEquals("Doe", request.trainerLastName());
        assertTrue(request.isActive());
        assertEquals(Duration.ofMinutes(90), request.trainingDuration());
        assertEquals(LocalDate.of(2026, 3, 5), request.trainingDate());
    }

    @Test
    void everyDeletedTrainingIsPublishedWithDeleteAction() {
        publisher.trainingsDeleted(List.of(training(), training()));

        ArgumentCaptor<TrainerWorkloadEvent> captor = ArgumentCaptor.forClass(TrainerWorkloadEvent.class);
        verify(eventPublisher, times(2)).publishEvent(captor.capture());
        captor.getAllValues().forEach(event -> assertEquals(ActionType.DELETE, event.request().actionType()));
    }

    @Test
    void currentTransactionIdIsAttachedToTheEvent() {
        try (var ignored = MDC.putCloseable(TransactionContext.MDC_KEY, "tx-42")) {
            publisher.trainingAdded(training());
        }

        ArgumentCaptor<TrainerWorkloadEvent> captor = ArgumentCaptor.forClass(TrainerWorkloadEvent.class);
        verify(eventPublisher).publishEvent(captor.capture());
        assertEquals("tx-42", captor.getValue().transactionId());
    }

    @Test
    void deletedTrainingsShareOneGeneratedTransactionIdOutsideARequest() {
        publisher.trainingsDeleted(List.of(training(), training()));

        ArgumentCaptor<TrainerWorkloadEvent> captor = ArgumentCaptor.forClass(TrainerWorkloadEvent.class);
        verify(eventPublisher, times(2)).publishEvent(captor.capture());
        List<TrainerWorkloadEvent> events = captor.getAllValues();
        assertNotNull(events.get(0).transactionId());
        assertEquals(events.get(0).transactionId(), events.get(1).transactionId());
    }

    @Test
    void nullTrainingCollectionIsIgnored() {
        publisher.trainingsDeleted(null);

        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }
}
