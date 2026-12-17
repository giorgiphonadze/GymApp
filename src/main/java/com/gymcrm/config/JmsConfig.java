package com.gymcrm.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.messaging.WorkloadMessagingProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.support.converter.MappingJackson2MessageConverter;
import org.springframework.jms.support.converter.MessageConverter;
import org.springframework.jms.support.converter.MessageType;

import java.util.Map;

@Configuration
@EnableConfigurationProperties(WorkloadMessagingProperties.class)
public class JmsConfig {
    public static final String TYPE_ID_PROPERTY = "_type";
    public static final String WORKLOAD_MESSAGE_TYPE = "trainerWorkloadUpdate";

    @Bean
    public MessageConverter jacksonJmsMessageConverter(ObjectMapper objectMapper) {
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper.copy().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
        converter.setTargetType(MessageType.TEXT);
        converter.setTypeIdPropertyName(TYPE_ID_PROPERTY);
        converter.setTypeIdMappings(Map.of(WORKLOAD_MESSAGE_TYPE, TrainerWorkloadRequest.class));
        return converter;
    }
}
