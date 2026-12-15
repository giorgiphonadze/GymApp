package com.gymcrm.workload.component.support;

import com.gymcrm.workload.config.JmsConfig;
import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessageCreator;

import java.time.Duration;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Plays the role of gym-crm on the workload queue and inspects the dead letter queues the service writes to.
 * Dead letters are correlated with the sent message by its JMS message id.
 */
public class WorkloadMessageDriver {
    private static final Logger log = LoggerFactory.getLogger(WorkloadMessageDriver.class);
    private static final String MESSAGE_GROUP_PROPERTY = "JMSXGroupID";
    private static final String BROKER_DEAD_LETTER_QUEUE = "ActiveMQ.DLQ";
    private static final String REASON_PROPERTY = "deadLetterReason";
    private static final String ORIGINAL_MESSAGE_ID_PROPERTY = "originalMessageId";

    private final JmsTemplate jmsTemplate;
    private final String queue;
    private final String deadLetterQueue;

    public WorkloadMessageDriver(JmsTemplate applicationTemplate, String queue, String deadLetterQueue,
                                 Duration deadLetterWait) {
        this.jmsTemplate = new JmsTemplate(applicationTemplate.getConnectionFactory());
        this.jmsTemplate.setMessageConverter(applicationTemplate.getMessageConverter());
        this.jmsTemplate.setReceiveTimeout(deadLetterWait.toMillis());
        this.queue = queue;
        this.deadLetterQueue = deadLetterQueue;
    }

    public String send(WorkloadUpdateRequest request) throws JMSException {
        String messageId = send(session -> {
            Message message = jmsTemplate.getMessageConverter().toMessage(request, session);
            if (request.trainerUsername() != null) {
                message.setStringProperty(MESSAGE_GROUP_PROPERTY, request.trainerUsername());
            }
            return message;
        });
        log.debug("Sent {} workload message {} for trainer {}", request.actionType(), messageId,
                request.trainerUsername());
        return messageId;
    }

    public String sendRaw(String text) throws JMSException {
        String messageId = send(session -> {
            TextMessage message = session.createTextMessage(text);
            message.setStringProperty(JmsConfig.TYPE_ID_PROPERTY, JmsConfig.WORKLOAD_MESSAGE_TYPE);
            return message;
        });
        log.debug("Sent raw workload message {}", messageId);
        return messageId;
    }

    public Optional<String> deadLetterReason(String messageId) throws JMSException {
        Message message = jmsTemplate.receiveSelected(deadLetterQueue,
                ORIGINAL_MESSAGE_ID_PROPERTY + " = '" + messageId + "'");
        return message == null ? Optional.empty() : Optional.ofNullable(message.getStringProperty(REASON_PROPERTY));
    }

    public Optional<String> brokerDeadLetterText(String messageId) throws JMSException {
        Message message = jmsTemplate.receiveSelected(BROKER_DEAD_LETTER_QUEUE, "JMSMessageID = '" + messageId + "'");
        return message == null ? Optional.empty() : Optional.of(((TextMessage) message).getText());
    }

    private String send(MessageCreator creator) throws JMSException {
        AtomicReference<Message> sent = new AtomicReference<>();
        jmsTemplate.send(queue, session -> {
            Message message = creator.createMessage(session);
            sent.set(message);
            return message;
        });
        return sent.get().getJMSMessageID();
    }
}
