package com.gymcrm.service;

import com.gymcrm.domain.Trainer;
import com.gymcrm.domain.Training;
import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.dto.TrainerWorkloadRequest.ActionType;
import com.gymcrm.messaging.TrainerWorkloadEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import java.util.Collection;

@Component
public class TrainerWorkloadPublisher {
    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadPublisher.class);

    private final ApplicationEventPublisher eventPublisher;

    public TrainerWorkloadPublisher(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void trainingAdded(Training training) {
        publish(training, ActionType.ADD);
    }

    public void trainingsDeleted(Collection<Training> trainings) {
        if (trainings == null) {
            return;
        }
        log.debug("Publishing {} deleted trainings to the workload service", trainings.size());
        trainings.forEach(training -> publish(training, ActionType.DELETE));
    }

    private void publish(Training training, ActionType actionType) {
        Trainer trainer = training.getTrainer();
        TrainerWorkloadRequest request = new TrainerWorkloadRequest(
                trainer.getUsername(), trainer.getFirstName(), trainer.getLastName(), trainer.isActive(),
                training.getTrainingDate(), training.getTrainingDuration().toMinutes(), actionType);
        log.debug("Scheduled {} workload update for trainer {} after transaction commit",
                actionType, trainer.getUsername());
        eventPublisher.publishEvent(new TrainerWorkloadEvent(request));
    }
}
