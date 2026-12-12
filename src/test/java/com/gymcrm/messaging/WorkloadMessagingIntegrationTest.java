package com.gymcrm.messaging;

import com.gymcrm.domain.Trainee;
import com.gymcrm.domain.Trainer;
import com.gymcrm.domain.Training;
import com.gymcrm.domain.TrainingType;
import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.dto.TrainerWorkloadRequest.ActionType;
import com.gymcrm.facade.GymFacade;
import com.gymcrm.service.TrainerWorkloadPublisher;
import jakarta.jms.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@SpringBootTest(properties = {
        "gym.messaging.workload.queue=it.trainer.workload.updates",
        "spring.jms.template.receive-timeout=2s"
})
@ActiveProfiles({"local", "test"})
class WorkloadMessagingIntegrationTest {
    private static final String QUEUE = "it.trainer.workload.updates";

    @Autowired
    private GymFacade facade;
    @Autowired
    private JmsTemplate jmsTemplate;
    @Autowired
    private TrainerWorkloadPublisher workloadPublisher;
    @Autowired
    private TransactionTemplate transactionTemplate;

    private String trainerUsername;
    private String traineeUsername;

    @BeforeEach
    void setUp() {
        trainerUsername = facade.createTrainer(new Trainer("Mia", "Mentor", TrainingType.YOGA)).user().getUsername();
        traineeUsername = facade.createTrainee(new Trainee("Tom", "Taker", null, "Street 1")).user().getUsername();
    }

    @Test
    void addedTrainingIsPublishedAsJsonMessageGroupedByTrainer() throws Exception {
        facade.createTraining(traineeUsername, trainerUsername, "Evening Yoga", LocalDate.of(2026, 5, 1), Duration.ofMinutes(45));

        Message message = jmsTemplate.receive(QUEUE);

        assertNotNull(message);
        assertEquals(trainerUsername, message.getStringProperty(TrainerWorkloadMessageSender.MESSAGE_GROUP_PROPERTY));
        TrainerWorkloadRequest request = (TrainerWorkloadRequest) jmsTemplate.getMessageConverter().fromMessage(message);
        assertEquals(ActionType.ADD, request.actionType());
        assertEquals(Duration.ofMinutes(45), request.trainingDuration());
        assertEquals(LocalDate.of(2026, 5, 1), request.trainingDate());
    }

    @Test
    void deletedTraineeProducesDeleteMessages() {
        facade.createTraining(traineeUsername, trainerUsername, "Yoga", LocalDate.of(2026, 5, 2), Duration.ofMinutes(30));
        jmsTemplate.receive(QUEUE);

        facade.deleteTrainee(traineeUsername);

        TrainerWorkloadRequest request = (TrainerWorkloadRequest) jmsTemplate.receiveAndConvert(QUEUE);
        assertNotNull(request);
        assertEquals(ActionType.DELETE, request.actionType());
        assertEquals(trainerUsername, request.trainerUsername());
    }

    @Test
    void nothingIsPublishedWhenTheTransactionRollsBack() {
        Trainer trainer = facade.getTrainer(trainerUsername).orElseThrow();
        Training training = new Training(trainer, null, "Yoga", TrainingType.YOGA, LocalDate.of(2026, 5, 3), Duration.ofMinutes(30));

        transactionTemplate.executeWithoutResult(status -> {
            workloadPublisher.trainingAdded(training);
            status.setRollbackOnly();
        });

        assertNull(jmsTemplate.receive(QUEUE));
    }
}
