package com.gymcrm.component;

import com.gymcrm.component.support.ComponentTestConfiguration;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@CucumberContextConfiguration
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "gym.messaging.workload.queue=" + ComponentTestConfiguration.WORKLOAD_QUEUE)
@ActiveProfiles({"local", "test"})
@Import(ComponentTestConfiguration.class)
public class CucumberSpringConfiguration {
}
