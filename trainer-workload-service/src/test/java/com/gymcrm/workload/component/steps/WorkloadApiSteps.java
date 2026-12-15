package com.gymcrm.workload.component.steps;

import com.gymcrm.workload.component.support.ScenarioContext;
import com.gymcrm.workload.component.support.WorkloadApiClient;
import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import com.gymcrm.workload.repository.TrainerWorkloadRepository;
import com.gymcrm.workload.service.TrainerWorkloadService;
import io.cucumber.java.Before;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.HttpMethod;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class WorkloadApiSteps {
    private final ScenarioContext context;
    private final WorkloadApiClient api;
    private final TrainerWorkloadService service;
    private final TrainerWorkloadRepository repository;

    public WorkloadApiSteps(ScenarioContext context, WorkloadApiClient api, TrainerWorkloadService service,
                            TrainerWorkloadRepository repository) {
        this.context = context;
        this.api = api;
        this.service = service;
        this.repository = repository;
    }

    @Before
    public void startWithoutWorkloads() {
        repository.deleteAll();
    }

    @Given("the following workload updates have been applied:")
    public void workloadUpdatesHaveBeenApplied(List<WorkloadUpdateRequest> updates) {
        updates.forEach(service::update);
    }

    @When("a client requests the workload of trainer {string}")
    public void requestsWorkload(String username) {
        api.getWorkload(username);
    }

    @When("a client searches workloads by first name {string} and last name {string}")
    public void searchesByFullName(String firstName, String lastName) {
        api.search(UriComponentsBuilder.newInstance()
                .queryParam("firstName", firstName)
                .queryParam("lastName", lastName)
                .toUriString());
    }

    @When("a client searches workloads by first name {string} only")
    public void searchesByFirstNameOnly(String firstName) {
        api.search(UriComponentsBuilder.newInstance().queryParam("firstName", firstName).toUriString());
    }

    @When("a client sends a {word} request to {string}")
    public void sendsRequest(String method, String path) {
        api.send(HttpMethod.valueOf(method), path);
    }

    @Then("the response status is {int}")
    public void responseStatusIs(int expected) {
        assertThat(context.status()).as("status of response %s", context.body()).isEqualTo(expected);
    }

    @Then("the response body is {string}")
    public void responseBodyIs(String expected) {
        assertThat(context.body()).isEqualTo(expected);
    }

    @Then("the response field {string} is {string}")
    public void responseFieldIs(String path, String expected) {
        assertThat(String.valueOf((Object) context.field(path))).isEqualTo(expected);
    }

    @Then("the summary reports {long} minutes for month {int} of {int}")
    public void summaryReportsMinutes(long minutes, int month, int year) {
        assertThat(context.reportedMinutes(year, month)).contains(minutes);
    }

    @Then("the summary reports no minutes for month {int} of {int}")
    public void summaryReportsNoMinutes(int month, int year) {
        assertThat(context.reportedMinutes(year, month)).isEmpty();
    }

    @Then("the summary covers the years {string}")
    public void summaryCoversYears(String years) {
        Map<String, ?> minutes = context.field("minutesByYearAndMonth");
        assertThat(minutes.keySet()).containsExactlyElementsOf(split(years));
    }

    @Then("the search returns the trainers {string}")
    public void searchReturnsTrainers(String usernames) {
        assertThat(context.<List<String>>field("[*].trainerUsername"))
                .containsExactlyInAnyOrderElementsOf(split(usernames));
    }

    private static List<String> split(String commaSeparated) {
        return commaSeparated.isBlank() ? List.of() : Arrays.stream(commaSeparated.split(",")).map(String::trim).toList();
    }
}
