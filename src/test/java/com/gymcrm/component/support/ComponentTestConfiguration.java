package com.gymcrm.component.support;

import io.cucumber.spring.ScenarioScope;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.jms.core.JmsTemplate;

import java.time.Duration;

@TestConfiguration(proxyBeanMethods = false)
public class ComponentTestConfiguration {
    public static final String WORKLOAD_QUEUE = "component.trainer.workload.updates";
    private static final Duration MESSAGE_WAIT = Duration.ofSeconds(1);

    @Bean
    @ScenarioScope
    public ScenarioContext scenarioContext() {
        return new ScenarioContext();
    }

    @Bean
    @ScenarioScope
    public GymApiClient gymApiClient(@Value("${local.server.port}") int port, ScenarioContext context) {
        return new GymApiClient("http://localhost:" + port, context);
    }

    @Bean
    public WorkloadQueueProbe workloadQueueProbe(JmsTemplate jmsTemplate) {
        return new WorkloadQueueProbe(jmsTemplate, WORKLOAD_QUEUE, MESSAGE_WAIT);
    }
}
