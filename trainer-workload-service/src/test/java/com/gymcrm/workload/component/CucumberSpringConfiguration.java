package com.gymcrm.workload.component;

import com.gymcrm.workload.component.support.ComponentTestConfiguration;
import com.gymcrm.workload.support.InMemoryMongoConfig;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "gym.messaging.workload.queue=" + ComponentTestConfiguration.WORKLOAD_QUEUE,
        "gym.messaging.workload.dead-letter-queue=" + ComponentTestConfiguration.DEAD_LETTER_QUEUE
})
@ActiveProfiles({"local", "test"})
@Import({InMemoryMongoConfig.class, ComponentTestConfiguration.class})
public class CucumberSpringConfiguration {
}
