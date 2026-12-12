package com.gymcrm.workload.messaging;

import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.logging.TransactionContext;
import com.gymcrm.workload.service.TrainerWorkloadService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.jms.support.JmsHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Component
public class TrainerWorkloadListener {
    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadListener.class);

    private final TrainerWorkloadService service;
    private final Validator validator;
    private final DeadLetterPublisher deadLetterPublisher;

    public TrainerWorkloadListener(TrainerWorkloadService service, Validator validator,
                                   DeadLetterPublisher deadLetterPublisher) {
        this.service = service;
        this.validator = validator;
        this.deadLetterPublisher = deadLetterPublisher;
    }

    @JmsListener(destination = "${gym.messaging.workload.queue}")
    public void onWorkloadUpdate(@Payload WorkloadUpdateRequest request,
                                 @Header(JmsHeaders.MESSAGE_ID) String messageId,
                                 @Header(name = JmsHeaders.REDELIVERED, defaultValue = "false") boolean redelivered,
                                 @Header(name = TransactionContext.JMS_PROPERTY, required = false) String transactionId) {
        MDC.put(TransactionContext.MDC_KEY, TransactionContext.resolve(transactionId));
        long startedAt = System.nanoTime();
        try {
            log.info("Transaction started: workload message {} with {} for trainer {}",
                    messageId, request.actionType(), request.trainerUsername());
            if (redelivered) {
                log.warn("Workload message {} is being redelivered after a previous failure", messageId);
            }
            process(request, messageId);
            log.info("Transaction completed: workload message {} handled in {} ms", messageId, elapsedMillis(startedAt));
        } catch (RuntimeException e) {
            log.error("Transaction failed: workload message {} after {} ms", messageId, elapsedMillis(startedAt), e);
            throw e;
        } finally {
            MDC.remove(TransactionContext.MDC_KEY);
        }
    }

    private void process(WorkloadUpdateRequest request, String messageId) {
        Set<ConstraintViolation<WorkloadUpdateRequest>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            deadLetterPublisher.publish(request, messageId, describe(violations));
            return;
        }
        service.update(request);
    }

    private String describe(Set<ConstraintViolation<WorkloadUpdateRequest>> violations) {
        return violations.stream()
                .sorted(Comparator.comparing(violation -> violation.getPropertyPath().toString()))
                .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                .collect(Collectors.joining("; "));
    }

    private static long elapsedMillis(long startedAt) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    }
}
