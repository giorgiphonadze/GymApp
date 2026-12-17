package com.gymcrm.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.dto.TrainerWorkloadRequest.ActionType;
import jakarta.jms.Session;
import jakarta.jms.TextMessage;
import org.apache.activemq.command.ActiveMQTextMessage;
import org.junit.jupiter.api.Test;
import org.springframework.jms.support.converter.MessageConverter;

import java.time.Duration;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JmsConfigTest {
    private static final TrainerWorkloadRequest REQUEST = new TrainerWorkloadRequest(
            "Jane.Doe", "Jane", "Doe", true, LocalDate.of(2026, 3, 5), Duration.ofMinutes(60), ActionType.DELETE);

    private final ObjectMapper objectMapper = JsonMapper.builder().findAndAddModules().build();
    private final MessageConverter converter = new JmsConfig().jacksonJmsMessageConverter(objectMapper);

    private TextMessage toMessage() throws Exception {
        Session session = mock(Session.class);
        when(session.createTextMessage(anyString())).thenAnswer(invocation -> {
            ActiveMQTextMessage message = new ActiveMQTextMessage();
            message.setText(invocation.getArgument(0));
            return message;
        });
        return (TextMessage) converter.toMessage(REQUEST, session);
    }

    @Test
    void requestIsSerializedAsJsonText() throws Exception {
        String json = toMessage().getText();

        assertTrue(json.contains("\"trainerUsername\":\"Jane.Doe\""));
        assertTrue(json.contains("\"isActive\":true"));
        assertTrue(json.contains("\"trainingDate\":\"2026-03-05\""));
        assertTrue(json.contains("\"trainingDurationMinutes\":60"));
        assertTrue(json.contains("\"actionType\":\"DELETE\""));
    }

    @Test
    void logicalTypeIdIsSentInsteadOfJavaClassName() throws Exception {
        assertEquals(JmsConfig.WORKLOAD_MESSAGE_TYPE, toMessage().getStringProperty(JmsConfig.TYPE_ID_PROPERTY));
    }

    @Test
    void messageCanBeReadBack() throws Exception {
        assertEquals(REQUEST, converter.fromMessage(toMessage()));
    }
}
