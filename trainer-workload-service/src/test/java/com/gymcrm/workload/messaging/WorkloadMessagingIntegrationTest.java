package com.gymcrm.workload.messaging;

import com.gymcrm.workload.config.JmsConfig;
import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.exception.TrainerNotFoundException;
import com.gymcrm.workload.model.ActionType;
import com.gymcrm.workload.service.TrainerWorkloadService;
import com.gymcrm.workload.support.InMemoryMongoConfig;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.ActiveProfiles;

import java.time.Duration;
import java.time.LocalDate;
import java.util.Map;

import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@ActiveProfiles({"local", "test"})
@Import(InMemoryMongoConfig.class)
class WorkloadMessagingIntegrationTest {
    private static final String QUEUE = "trainer.workload.updates";
    private static final String DLQ = "trainer.workload.updates.dlq";
    private static final String BROKER_DLQ = "ActiveMQ.DLQ";

    @Autowired
    private JmsTemplate jmsTemplate;
    @Autowired
    private TrainerWorkloadService service;

    private void sendGroupedByTrainer(WorkloadUpdateRequest request) {
        jmsTemplate.convertAndSend(QUEUE, request, message -> {
            message.setStringProperty("JMSXGroupID", request.trainerUsername());
            return message;
        });
    }

    @Test
    void addAndDeleteMessagesAreAppliedToTrainerWorkload() {
        LocalDate date = LocalDate.of(2026, 4, 10);
        sendGroupedByTrainer(new WorkloadUpdateRequest("Ann.Lee", "Ann", "Lee", true, date, 90, ActionType.ADD));
        sendGroupedByTrainer(new WorkloadUpdateRequest("Ann.Lee", "Ann", "Lee", true, date, 30, ActionType.DELETE));

        await().atMost(Duration.ofSeconds(10)).ignoreException(TrainerNotFoundException.class).untilAsserted(() ->
                assertEquals(Map.of(2026, Map.of(4, 60L)), service.getSummary("Ann.Lee").minutesByYearAndMonth()));
        assertEquals(1, service.findByFullName("Ann", "Lee").size());
    }

    @Test
    void messageWithMissingInformationEndsUpInDeadLetterQueue() throws Exception {
        jmsTemplate.convertAndSend(QUEUE, new WorkloadUpdateRequest("Bob.Ray", null, "Ray", true, null, 45, ActionType.ADD));

        Message deadLetter = jmsTemplate.receive(DLQ);

        assertNotNull(deadLetter);
        assertEquals("trainerFirstName: Trainer first name is required; trainingDate: Training date is required",
                deadLetter.getStringProperty(DeadLetterPublisher.REASON_PROPERTY));
        assertNotNull(deadLetter.getStringProperty(DeadLetterPublisher.ORIGINAL_MESSAGE_ID_PROPERTY));
    }

    @Test
    void unreadableMessageIsMovedToBrokerDeadLetterQueueAfterRedeliveries() throws Exception {
        jmsTemplate.send(QUEUE, session -> {
            Message message = session.createTextMessage("{not json");
            message.setStringProperty(JmsConfig.TYPE_ID_PROPERTY, JmsConfig.WORKLOAD_MESSAGE_TYPE);
            return message;
        });

        Message deadLetter = jmsTemplate.receive(BROKER_DLQ);

        assertNotNull(deadLetter);
        assertEquals("{not json", ((TextMessage) deadLetter).getText());
    }
}
