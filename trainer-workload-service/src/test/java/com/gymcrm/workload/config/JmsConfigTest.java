package com.gymcrm.workload.config;

import com.fasterxml.jackson.databind.json.JsonMapper;
import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.messaging.WorkloadListenerErrorHandler;
import com.gymcrm.workload.messaging.WorkloadMessagingProperties;
import com.gymcrm.workload.messaging.WorkloadMessagingProperties.Redelivery;
import com.gymcrm.workload.model.ActionType;
import org.apache.activemq.ActiveMQConnectionFactory;
import org.apache.activemq.RedeliveryPolicy;
import org.apache.activemq.command.ActiveMQTextMessage;
import org.junit.jupiter.api.Test;
import org.springframework.jms.support.converter.MessageConversionException;
import org.springframework.jms.support.converter.MessageConverter;

import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JmsConfigTest {
    private static final WorkloadMessagingProperties PROPERTIES = new WorkloadMessagingProperties(
            "trainer.workload.updates", "trainer.workload.updates.dlq", new Redelivery(4, Duration.ofMillis(500), 2));

    private final JmsConfig config = new JmsConfig();
    private final MessageConverter converter =
            config.jacksonJmsMessageConverter(JsonMapper.builder().findAndAddModules().build());

    private ActiveMQTextMessage message(String json, String typeId) throws Exception {
        ActiveMQTextMessage message = new ActiveMQTextMessage();
        message.setText(json);
        if (typeId != null) {
            message.setStringProperty(JmsConfig.TYPE_ID_PROPERTY, typeId);
        }
        return message;
    }

    @Test
    void jsonMessageFromGymCrmIsConvertedToRequest() throws Exception {
        String json = """
                {"trainerUsername":"Jane.Doe","trainerFirstName":"Jane","trainerLastName":"Doe","isActive":true,
                 "trainingDate":"2026-03-05","trainingDurationMinutes":60,"actionType":"ADD"}""";

        Object converted = converter.fromMessage(message(json, JmsConfig.WORKLOAD_MESSAGE_TYPE));

        assertEquals(new WorkloadUpdateRequest("Jane.Doe", "Jane", "Doe", true,
                LocalDate.of(2026, 3, 5), 60, ActionType.ADD), converted);
    }

    @Test
    void messageWithoutTypeIdIsRejected() throws Exception {
        ActiveMQTextMessage message = message("{}", null);

        assertThrows(MessageConversionException.class, () -> converter.fromMessage(message));
    }

    @Test
    void malformedJsonIsRejected() throws Exception {
        ActiveMQTextMessage message = message("{not json", JmsConfig.WORKLOAD_MESSAGE_TYPE);

        assertThrows(MessageConversionException.class, () -> converter.fromMessage(message));
    }

    @Test
    void redeliveryPolicyIsTakenFromProperties() {
        ActiveMQConnectionFactory connectionFactory = new ActiveMQConnectionFactory();

        config.redeliveryPolicyCustomizer(PROPERTIES).customize(connectionFactory);

        RedeliveryPolicy policy = connectionFactory.getRedeliveryPolicy();
        assertEquals(4, policy.getMaximumRedeliveries());
        assertEquals(500, policy.getInitialRedeliveryDelay());
        assertEquals(2, policy.getBackOffMultiplier());
        assertTrue(policy.isUseExponentialBackOff());
    }

    @Test
    void listenerErrorsAreLoggedWithoutBeingRethrown() {
        WorkloadListenerErrorHandler handler = new WorkloadListenerErrorHandler(PROPERTIES);

        assertDoesNotThrow(() -> handler.handleError(new IllegalStateException("boom")));
    }
}
