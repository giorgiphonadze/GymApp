package com.gymcrm.workload.messaging;

import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

@Component
public class DeadLetterPublisher {
    private static final Logger log = LoggerFactory.getLogger(DeadLetterPublisher.class);
    static final String REASON_PROPERTY = "deadLetterReason";
    static final String ORIGINAL_MESSAGE_ID_PROPERTY = "originalMessageId";

    private final JmsTemplate jmsTemplate;
    private final WorkloadMessagingProperties properties;

    public DeadLetterPublisher(JmsTemplate jmsTemplate, WorkloadMessagingProperties properties) {
        this.jmsTemplate = jmsTemplate;
        this.properties = properties;
    }

    public void publish(WorkloadUpdateRequest request, String originalMessageId, String reason) {
        jmsTemplate.convertAndSend(properties.deadLetterQueue(), request, message -> {
            message.setStringProperty(REASON_PROPERTY, reason);
            message.setStringProperty(ORIGINAL_MESSAGE_ID_PROPERTY, originalMessageId);
            return message;
        });
        log.warn("Moved invalid workload message {} to dead letter queue {}: {}",
                originalMessageId, properties.deadLetterQueue(), reason);
    }
}
