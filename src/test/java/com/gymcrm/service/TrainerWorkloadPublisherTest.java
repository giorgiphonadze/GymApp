package com.gymcrm.service;

import com.gymcrm.client.TrainerWorkloadClient;
import com.gymcrm.domain.Trainer;
import com.gymcrm.domain.Training;
import com.gymcrm.domain.TrainingType;
import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.dto.TrainerWorkloadRequest.ActionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadPublisherTest {

    @Mock
    private TrainerWorkloadClient client;
    @InjectMocks
    private TrainerWorkloadPublisher publisher;

    private Training training() {
        Trainer trainer = new Trainer("Jane", "Doe", TrainingType.YOGA);
        trainer.setUsername("Jane.Doe");
        return new Training(trainer, null, "Morning", TrainingType.YOGA, LocalDate.of(2026, 3, 5), Duration.ofMinutes(90));
    }

    @Test
    void addedTrainingIsSentWithAddAction() {
        publisher.trainingAdded(training());

        ArgumentCaptor<TrainerWorkloadRequest> captor = ArgumentCaptor.forClass(TrainerWorkloadRequest.class);
        verify(client).updateWorkload(captor.capture());
        assertEquals(ActionType.ADD, captor.getValue().actionType());
        assertEquals("Jane.Doe", captor.getValue().trainerUsername());
        assertEquals(90, captor.getValue().trainingDurationMinutes());
        assertEquals(LocalDate.of(2026, 3, 5), captor.getValue().trainingDate());
    }

    @Test
    void everyDeletedTrainingIsSentWithDeleteAction() {
        publisher.trainingsDeleted(List.of(training(), training()));

        ArgumentCaptor<TrainerWorkloadRequest> captor = ArgumentCaptor.forClass(TrainerWorkloadRequest.class);
        verify(client, times(2)).updateWorkload(captor.capture());
        captor.getAllValues().forEach(request -> assertEquals(ActionType.DELETE, request.actionType()));
    }

    @Test
    void nullTrainingCollectionIsIgnored() {
        publisher.trainingsDeleted(null);

        verify(client, never()).updateWorkload(any());
    }
}

