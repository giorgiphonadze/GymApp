package com.gymcrm.component.support;

import com.gymcrm.dto.TrainerWorkloadRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.core.JmsTemplate;

import java.time.Duration;
import java.util.Optional;

/**
 * Plays the role of trainer-workload-service by reading the workload queue, so the gym component can be verified
 * without the real consumer. Messages are selected by trainer, which keeps scenarios independent of each other.
 */
public class WorkloadQueueProbe {
    private static final Logger log = LoggerFactory.getLogger(WorkloadQueueProbe.class);
    private static final String MESSAGE_GROUP_PROPERTY = "JMSXGroupID";

    private final JmsTemplate jmsTemplate;
    private final String queue;

    public WorkloadQueueProbe(JmsTemplate applicationTemplate, String queue, Duration wait) {
        this.jmsTemplate = new JmsTemplate(applicationTemplate.getConnectionFactory());
        this.jmsTemplate.setMessageConverter(applicationTemplate.getMessageConverter());
        this.jmsTemplate.setReceiveTimeout(wait.toMillis());
        this.queue = queue;
    }

    public Optional<TrainerWorkloadRequest> nextMessageFor(String trainerUsername) {
        String selector = MESSAGE_GROUP_PROPERTY + " = '" + trainerUsername + "'";
        TrainerWorkloadRequest request = (TrainerWorkloadRequest) jmsTemplate.receiveSelectedAndConvert(queue, selector);
        log.debug("Workload message for trainer {} on {}: {}", trainerUsername, queue,
                request == null ? "none" : request.actionType());
        return Optional.ofNullable(request);
    }
}
