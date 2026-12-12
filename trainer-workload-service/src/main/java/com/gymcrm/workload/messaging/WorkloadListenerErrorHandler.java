package com.gymcrm.workload.messaging;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.ErrorHandler;

@Component
public class WorkloadListenerErrorHandler implements ErrorHandler {
    private static final Logger log = LoggerFactory.getLogger(WorkloadListenerErrorHandler.class);

    private final WorkloadMessagingProperties properties;

    public WorkloadListenerErrorHandler(WorkloadMessagingProperties properties) {
        this.properties = properties;
    }

    @Override
    public void handleError(Throwable error) {
        log.error("Processing of a workload message from queue {} failed: {}; the transaction was rolled back and the "
                        + "broker will redeliver it up to {} times before moving it to its dead letter queue",
                properties.queue(), error.getMessage(), properties.redelivery().maxRedeliveries());
        log.debug("Workload message failure details", error);
    }
}
