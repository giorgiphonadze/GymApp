package com.gymcrm.messaging;

import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.dto.TrainerWorkloadRequest.ActionType;
import jakarta.jms.Message;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jms.UncategorizedJmsException;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.jms.core.MessagePostProcessor;

import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadMessageSenderTest {
    private static final String QUEUE = "trainer.workload.updates";
    private static final TrainerWorkloadRequest REQUEST = new TrainerWorkloadRequest(
            "Jane.Doe", "Jane", "Doe", true, LocalDate.of(2026, 3, 5), Duration.ofMinutes(60), ActionType.ADD);

    @Mock
    private JmsTemplate jmsTemplate;

    private TrainerWorkloadMessageSender sender;

    @BeforeEach
    void setUp() {
        sender = new TrainerWorkloadMessageSender(jmsTemplate, new WorkloadMessagingProperties(QUEUE));
    }

    @Test
    void requestIsSentToConfiguredQueue() {
        sender.send(new TrainerWorkloadEvent(REQUEST));

        verify(jmsTemplate).convertAndSend(eq(QUEUE), eq(REQUEST), any(MessagePostProcessor.class));
    }

    @Test
    void messagesAreGroupedByTrainerToPreserveOrderAcrossConsumers() throws Exception {
        sender.send(new TrainerWorkloadEvent(REQUEST));
        ArgumentCaptor<MessagePostProcessor> captor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(jmsTemplate).convertAndSend(eq(QUEUE), eq(REQUEST), captor.capture());
        Message message = mock(Message.class);

        Message processed = captor.getValue().postProcessMessage(message);

        assertSame(message, processed);
        verify(message).setStringProperty(TrainerWorkloadMessageSender.MESSAGE_GROUP_PROPERTY, "Jane.Doe");
    }

    @Test
    void brokerFailureDoesNotBreakTheCommittedBusinessOperation() {
        doThrow(new UncategorizedJmsException("broker down"))
                .when(jmsTemplate).convertAndSend(eq(QUEUE), eq(REQUEST), any(MessagePostProcessor.class));

        assertDoesNotThrow(() -> sender.send(new TrainerWorkloadEvent(REQUEST)));
    }
}
