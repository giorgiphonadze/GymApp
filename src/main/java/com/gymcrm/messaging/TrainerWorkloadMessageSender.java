package com.gymcrm.messaging;

import com.gymcrm.dto.TrainerWorkloadRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.JmsException;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessagePostProcessor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class TrainerWorkloadMessageSender {
    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadMessageSender.class);
    static final String MESSAGE_GROUP_PROPERTY = "JMSXGroupID";

    private final JmsTemplate jmsTemplate;
    private final WorkloadMessagingProperties properties;

    public TrainerWorkloadMessageSender(JmsTemplate jmsTemplate, WorkloadMessagingProperties properties) {
        this.jmsTemplate = jmsTemplate;
        this.properties = properties;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void send(TrainerWorkloadEvent event) {
        TrainerWorkloadRequest request = event.request();
        try {
            jmsTemplate.convertAndSend(properties.queue(), request, groupedByTrainer(request.trainerUsername()));
            log.info("Sent {} workload message for trainer {} to queue {}",
                    request.actionType(), request.trainerUsername(), properties.queue());
            log.debug("Workload message details: date={}, durationMinutes={}",
                    request.trainingDate(), request.trainingDurationMinutes());
        } catch (JmsException e) {
            log.error("Failed to send {} workload message for trainer {} on {} to queue {}",
                    request.actionType(), request.trainerUsername(), request.trainingDate(), properties.queue(), e);
        }
    }

    private MessagePostProcessor groupedByTrainer(String trainerUsername) {
        return message -> {
            message.setStringProperty(MESSAGE_GROUP_PROPERTY, trainerUsername);
            return message;
        };
    }
}
