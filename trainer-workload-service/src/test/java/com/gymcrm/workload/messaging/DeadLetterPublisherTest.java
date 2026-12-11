package com.gymcrm.workload.messaging;

import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.messaging.WorkloadMessagingProperties.Redelivery;
import jakarta.jms.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessagePostProcessor;

import java.time.Duration;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class DeadLetterPublisherTest {
    private static final String DLQ = "trainer.workload.updates.dlq";
    private static final WorkloadUpdateRequest REQUEST = new WorkloadUpdateRequest(
            "Jane.Doe", null, "Doe", true, null, 60, null);

    @Mock
    private JmsTemplate jmsTemplate;

    private DeadLetterPublisher publisher;

    @BeforeEach
    void setUp() {
        WorkloadMessagingProperties properties = new WorkloadMessagingProperties(
                "trainer.workload.updates", DLQ, new Redelivery(3, Duration.ofSeconds(1), 2));
        publisher = new DeadLetterPublisher(jmsTemplate, properties);
    }

    @Test
    void invalidMessageIsSentToDeadLetterQueueWithReasonAndOriginalId() throws Exception {
        publisher.publish(REQUEST, "ID:msg-1", "trainingDate: Training date is required");

        ArgumentCaptor<MessagePostProcessor> captor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(jmsTemplate).convertAndSend(eq(DLQ), eq(REQUEST), captor.capture());
        Message message = mock(Message.class);
        captor.getValue().postProcessMessage(message);
        verify(message).setStringProperty(DeadLetterPublisher.REASON_PROPERTY, "trainingDate: Training date is required");
        verify(message).setStringProperty(DeadLetterPublisher.ORIGINAL_MESSAGE_ID_PROPERTY, "ID:msg-1");
    }
}
