package com.gymcrm.messaging;

import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.logging.TransactionContext;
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
            jmsTemplate.convertAndSend(properties.queue(), request,
                    withHeaders(request.trainerUsername(), event.transactionId()));
            log.info("Sent {} workload message for trainer {} to queue {} in transaction {}",
                    request.actionType(), request.trainerUsername(), properties.queue(), event.transactionId());
            log.debug("Workload message details: date={}, duration={}",
                    request.trainingDate(), request.trainingDuration());
        } catch (JmsException e) {
            log.error("Failed to send {} workload message for trainer {} on {} to queue {}",
                    request.actionType(), request.trainerUsername(), request.trainingDate(), properties.queue(), e);
        }
    }

    private MessagePostProcessor withHeaders(String trainerUsername, String transactionId) {
        return message -> {
            message.setStringProperty(MESSAGE_GROUP_PROPERTY, trainerUsername);
            message.setStringProperty(TransactionContext.JMS_PROPERTY, transactionId);
            return message;
        };
    }
}
