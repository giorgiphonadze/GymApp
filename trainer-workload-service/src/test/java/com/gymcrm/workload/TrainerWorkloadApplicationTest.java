package com.gymcrm.workload;

import com.gymcrm.workload.support.InMemoryMongoConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles({"local", "test"})
@Import(InMemoryMongoConfig.class)
class TrainerWorkloadApplicationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Test
    void healthEndpointReportsUp() {
        assertEquals(HttpStatus.OK, restTemplate.getForEntity("/actuator/health", String.class).getStatusCode());
    }

    @Test
    void openApiContractIsPublished() {
        assertEquals(HttpStatus.OK, restTemplate.getForEntity("/v3/api-docs", String.class).getStatusCode());
    }

    @Test
    void unknownTrainerYieldsNotFoundInsteadOfServerError() {
        assertEquals(HttpStatus.NOT_FOUND,
                restTemplate.getForEntity("/api/trainer-workloads/nobody", String.class).getStatusCode());
    }
}

