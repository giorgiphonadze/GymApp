package com.gymcrm.workload.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.messaging.WorkloadListenerErrorHandler;
import com.gymcrm.workload.messaging.WorkloadMessagingProperties;
import jakarta.jms.ConnectionFactory;
import org.apache.activemq.RedeliveryPolicy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.jms.DefaultJmsListenerContainerFactoryConfigurer;
import org.springframework.boot.autoconfigure.jms.activemq.ActiveMQConnectionFactoryCustomizer;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jms.config.DefaultJmsListenerContainerFactory;
import org.springframework.jms.support.converter.MappingJackson2MessageConverter;
import org.springframework.jms.support.converter.MessageConverter;
import org.springframework.jms.support.converter.MessageType;

import java.util.Map;

@Configuration
@EnableConfigurationProperties(WorkloadMessagingProperties.class)
public class JmsConfig {
    private static final Logger log = LoggerFactory.getLogger(JmsConfig.class);
    public static final String TYPE_ID_PROPERTY = "_type";
    public static final String WORKLOAD_MESSAGE_TYPE = "trainerWorkloadUpdate";

    @Bean
    public MessageConverter jacksonJmsMessageConverter(ObjectMapper objectMapper) {
        MappingJackson2MessageConverter converter = new MappingJackson2MessageConverter();
        converter.setObjectMapper(objectMapper.copy().disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS));
        converter.setTargetType(MessageType.TEXT);
        converter.setTypeIdPropertyName(TYPE_ID_PROPERTY);
        converter.setTypeIdMappings(Map.of(WORKLOAD_MESSAGE_TYPE, WorkloadUpdateRequest.class));
        return converter;
    }

    @Bean
    public DefaultJmsListenerContainerFactory jmsListenerContainerFactory(
            DefaultJmsListenerContainerFactoryConfigurer configurer, ConnectionFactory connectionFactory,
            WorkloadListenerErrorHandler errorHandler) {
        DefaultJmsListenerContainerFactory factory = new DefaultJmsListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setErrorHandler(errorHandler);
        return factory;
    }

    @Bean
    public ActiveMQConnectionFactoryCustomizer redeliveryPolicyCustomizer(WorkloadMessagingProperties properties) {
        WorkloadMessagingProperties.Redelivery redelivery = properties.redelivery();
        return connectionFactory -> {
            RedeliveryPolicy policy = connectionFactory.getRedeliveryPolicy();
            policy.setMaximumRedeliveries(redelivery.maxRedeliveries());
            policy.setInitialRedeliveryDelay(redelivery.initialDelay().toMillis());
            policy.setRedeliveryDelay(redelivery.initialDelay().toMillis());
            policy.setUseExponentialBackOff(redelivery.backOffMultiplier() > 1);
            policy.setBackOffMultiplier(redelivery.backOffMultiplier());
            log.info("Configured ActiveMQ redelivery: max {} attempts, initial delay {}, back-off x{}",
                    redelivery.maxRedeliveries(), redelivery.initialDelay(), redelivery.backOffMultiplier());
        };
    }
}
