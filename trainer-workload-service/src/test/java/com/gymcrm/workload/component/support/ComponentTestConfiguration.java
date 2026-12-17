package com.gymcrm.workload.component.support;

import io.cucumber.spring.ScenarioScope;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jms.core.JmsTemplate;

import java.time.Duration;

@TestConfiguration(proxyBeanMethods = false)
public class ComponentTestConfiguration {
    public static final String WORKLOAD_QUEUE = "component.trainer.workload.updates";
    public static final String DEAD_LETTER_QUEUE = "component.trainer.workload.updates.dlq";
    private static final Duration DEAD_LETTER_WAIT = Duration.ofSeconds(10);

    @Bean
    @ScenarioScope
    public ScenarioContext scenarioContext() {
        return new ScenarioContext();
    }

    @Bean
    @ScenarioScope
    public WorkloadApiClient workloadApiClient(@Value("${local.server.port}") int port, ScenarioContext context) {
        return new WorkloadApiClient("http://localhost:" + port, context);
    }

    @Bean
    public WorkloadMessageDriver workloadMessageDriver(JmsTemplate jmsTemplate) {
        return new WorkloadMessageDriver(jmsTemplate, WORKLOAD_QUEUE, DEAD_LETTER_QUEUE, DEAD_LETTER_WAIT);
    }
}
