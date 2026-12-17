package com.gymcrm.messaging;

import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.dto.TrainerWorkloadRequest.ActionType;
import com.gymcrm.logging.TransactionContext;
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
    private static final String TRANSACTION_ID = "tx-123";
    private static final TrainerWorkloadRequest REQUEST = new TrainerWorkloadRequest(
            "Jane.Doe", "Jane", "Doe", true, LocalDate.of(2026, 3, 5), Duration.ofMinutes(60), ActionType.ADD);
    private static final TrainerWorkloadEvent EVENT = new TrainerWorkloadEvent(REQUEST, TRANSACTION_ID);

    @Mock
    private JmsTemplate jmsTemplate;

    private TrainerWorkloadMessageSender sender;

    @BeforeEach
    void setUp() {
        sender = new TrainerWorkloadMessageSender(jmsTemplate, new WorkloadMessagingProperties(QUEUE));
    }

    private Message postProcessSentMessage() throws Exception {
        ArgumentCaptor<MessagePostProcessor> captor = ArgumentCaptor.forClass(MessagePostProcessor.class);
        verify(jmsTemplate).convertAndSend(eq(QUEUE), eq(REQUEST), captor.capture());
        Message message = mock(Message.class);
        assertSame(message, captor.getValue().postProcessMessage(message));
        return message;
    }

    @Test
    void requestIsSentToConfiguredQueue() {
        sender.send(EVENT);

        verify(jmsTemplate).convertAndSend(eq(QUEUE), eq(REQUEST), any(MessagePostProcessor.class));
    }

    @Test
    void messagesAreGroupedByTrainerToPreserveOrderAcrossConsumers() throws Exception {
        sender.send(EVENT);

        verify(postProcessSentMessage()).setStringProperty(TrainerWorkloadMessageSender.MESSAGE_GROUP_PROPERTY, "Jane.Doe");
    }

    @Test
    void transactionIdIsPropagatedToTheWorkloadService() throws Exception {
        sender.send(EVENT);

        verify(postProcessSentMessage()).setStringProperty(TransactionContext.JMS_PROPERTY, TRANSACTION_ID);
    }

    @Test
    void brokerFailureDoesNotBreakTheCommittedBusinessOperation() {
        doThrow(new UncategorizedJmsException("broker down"))
                .when(jmsTemplate).convertAndSend(eq(QUEUE), eq(REQUEST), any(MessagePostProcessor.class));

        assertDoesNotThrow(() -> sender.send(EVENT));
    }
}
