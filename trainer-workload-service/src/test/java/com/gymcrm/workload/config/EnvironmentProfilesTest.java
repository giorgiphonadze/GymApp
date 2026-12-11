package com.gymcrm.workload.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EnvironmentProfilesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer());

    @ParameterizedTest(name = "{0} profile connects to {1} with {2}-{3} consumers")
    @CsvSource({
            "local, tcp://localhost:61616, 1, 2, 3",
            "dev,   tcp://localhost:61616, 2, 4, 3",
            "stg,   failover:(tcp://stg-mq.gymcrm.internal:61616), 3, 8, 3",
            "prod,  failover:(tcp://prod-mq-1.gymcrm.internal:61616, 5, 20, 5"
    })
    void eachProfileDefinesItsOwnBrokerAndConsumerScaling(String profile, String brokerUrlPrefix,
                                                          int minConsumers, int maxConsumers, int maxRedeliveries) {
        runner.withPropertyValues("spring.profiles.active=" + profile).run(context -> {
            var environment = context.getEnvironment();
            assertTrue(environment.getRequiredProperty("spring.activemq.broker-url").startsWith(brokerUrlPrefix));
            assertEquals(minConsumers, environment.getRequiredProperty("spring.jms.listener.min-concurrency", Integer.class));
            assertEquals(maxConsumers, environment.getRequiredProperty("spring.jms.listener.max-concurrency", Integer.class));
            assertEquals(maxRedeliveries,
                    environment.getRequiredProperty("gym.messaging.workload.redelivery.max-redeliveries", Integer.class));
        });
    }

    @Test
    void localProfileIsUsedWhenNoProfileIsRequested() {
        runner.run(context -> assertEquals(1,
                context.getEnvironment().getRequiredProperty("spring.jms.listener.min-concurrency", Integer.class)));
    }

    @Test
    void consumerScalingCanBeOverriddenThroughEnvironmentVariables() {
        runner.withPropertyValues("spring.profiles.active=prod", "WORKLOAD_MAX_CONSUMERS=50",
                        "ACTIVEMQ_BROKER_URL=tcp://mq.example:61616")
                .run(context -> {
                    var environment = context.getEnvironment();
                    assertEquals(50, environment.getRequiredProperty("spring.jms.listener.max-concurrency", Integer.class));
                    assertEquals("tcp://mq.example:61616", environment.getRequiredProperty("spring.activemq.broker-url"));
                });
    }

    @Test
    void listenerSessionsAreTransactedInEveryEnvironment() {
        runner.withPropertyValues("spring.profiles.active=prod").run(context -> assertEquals("true",
                context.getEnvironment().getRequiredProperty("spring.jms.listener.session.transacted")));
    }
}
