package com.gymcrm.integration.steps;

import com.fasterxml.jackson.databind.JsonNode;
import com.gymcrm.integration.support.HttpResult;
import com.gymcrm.integration.support.ScenarioState;
import com.gymcrm.integration.support.WorkloadServiceClient;
import io.cucumber.java.en.Then;

import java.time.Duration;
import java.util.List;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Verifies the effects of gym-crm actions as seen through the public API of trainer-workload-service. The services
 * communicate asynchronously, so positive outcomes are awaited and negative ones must hold for a steady period.
 */
public class WorkloadServiceSteps {
    private static final Duration SYNC_TIMEOUT = Duration.ofSeconds(15);
    private static final Duration POLL_INTERVAL = Duration.ofMillis(250);
    private static final Duration STEADY_PERIOD = Duration.ofSeconds(3);

    private final ScenarioState state;
    private final WorkloadServiceClient workloadService;

    public WorkloadServiceSteps(ScenarioState state, WorkloadServiceClient workloadService) {
        this.state = state;
        this.workloadService = workloadService;
    }

    @Then("the workload service eventually reports {long} minutes for {string} in month {int} of {int}")
    public void eventuallyReportsMinutes(long minutes, String trainerAlias, int month, int year) {
        String username = state.user(trainerAlias).username();
        await().atMost(SYNC_TIMEOUT).pollInterval(POLL_INTERVAL).pollInSameThread()
                .untilAsserted(() -> assertThat(reportedMinutes(username, year, month)).isEqualTo(minutes));
    }

    @Then("the workload service still reports {long} minutes for {string} in month {int} of {int}")
    public void stillReportsMinutes(long minutes, String trainerAlias, int month, int year) {
        String username = state.user(trainerAlias).username();
        await().during(STEADY_PERIOD).atMost(STEADY_PERIOD.plus(SYNC_TIMEOUT)).pollInterval(POLL_INTERVAL)
                .pollInSameThread()
                .until(() -> reportedMinutes(username, year, month) == minutes);
    }

    @Then("the workload service has no workload for {string}")
    public void hasNoWorkload(String trainerAlias) {
        String username = state.user(trainerAlias).username();
        await().during(STEADY_PERIOD).atMost(STEADY_PERIOD.plus(SYNC_TIMEOUT)).pollInterval(POLL_INTERVAL)
                .pollInSameThread()
                .until(() -> workloadService.getWorkload(username).status() == 404);
    }

    @Then("the workload service shows {string} as {string} {string} with active status {word}")
    public void showsTrainerProfile(String trainerAlias, String firstName, String lastName, String active) {
        String username = state.user(trainerAlias).username();
        await().atMost(SYNC_TIMEOUT).pollInterval(POLL_INTERVAL).pollInSameThread().untilAsserted(() -> {
            HttpResult response = workloadService.getWorkload(username);
            assertThat(response.status()).isEqualTo(200);
            JsonNode summary = response.json();
            assertThat(summary.get("trainerFirstName").asText()).isEqualTo(firstName);
            assertThat(summary.get("trainerLastName").asText()).isEqualTo(lastName);
            assertThat(summary.get("isActive").asBoolean()).isEqualTo(Boolean.parseBoolean(active));
        });
    }

    @Then("the workload service eventually finds {string} when searching for {string} {string}")
    public void eventuallyFindsTrainer(String trainerAlias, String firstName, String lastName) {
        String username = state.user(trainerAlias).username();
        await().atMost(SYNC_TIMEOUT).pollInterval(POLL_INTERVAL).pollInSameThread().untilAsserted(() -> {
            HttpResult response = workloadService.search(firstName, lastName);
            assertThat(response.status()).isEqualTo(200);
            List<String> usernames = StreamSupport.stream(response.json().spliterator(), false)
                    .map(summary -> summary.get("trainerUsername").asText())
                    .toList();
            assertThat(usernames).contains(username);
        });
    }

    private long reportedMinutes(String username, int year, int month) {
        HttpResult response = workloadService.getWorkload(username);
        if (response.status() == 404) {
            return 0;
        }
        assertThat(response.status()).as("workload service response %s", response.body()).isEqualTo(200);
        return response.json().path("minutesByYearAndMonth").path(String.valueOf(year)).path(String.valueOf(month))
                .asLong(0);
    }
}
