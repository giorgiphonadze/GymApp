package com.gymcrm.component.steps;

import com.gymcrm.component.support.GymApiClient;
import com.gymcrm.component.support.JsonBodies;
import com.gymcrm.component.support.ScenarioContext;
import com.gymcrm.component.support.WorkloadQueueProbe;
import com.gymcrm.dto.TrainerWorkloadRequest;
import com.gymcrm.dto.TrainerWorkloadRequest.ActionType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.HttpMethod;

import java.time.Duration;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class TrainingSteps {
    private static final String DEFAULT_TRAINING_NAME = "Session";

    private final ScenarioContext context;
    private final GymApiClient api;
    private final WorkloadQueueProbe workloadQueue;
    private TrainerWorkloadRequest receivedMessage;

    public TrainingSteps(ScenarioContext context, GymApiClient api, WorkloadQueueProbe workloadQueue) {
        this.context = context;
        this.api = api;
        this.workloadQueue = workloadQueue;
    }

    @Given("{string} has a training with {string} on {string} lasting {int} minutes")
    public void hasTraining(String traineeAlias, String trainerAlias, String date, int minutes) {
        addTraining(traineeAlias, traineeAlias, trainerAlias, DEFAULT_TRAINING_NAME, date, minutes);
        assertThat(context.status()).as("training creation: %s", context.body()).isEqualTo(200);
        assertThat(workloadQueue.nextMessageFor(context.usernameOf(trainerAlias)))
                .as("ADD workload message of the existing training").isPresent();
    }

    @When("{string} adds a training {string} with {string} on {string} lasting {int} minutes")
    public void addsNamedTraining(String traineeAlias, String name, String trainerAlias, String date, int minutes) {
        addTraining(traineeAlias, traineeAlias, trainerAlias, name, date, minutes);
    }

    @When("{string} adds a training for {string} with {string} on {string} lasting {int} minutes")
    public void addsTrainingFor(String alias, String traineeAlias, String trainerAlias, String date, int minutes) {
        addTraining(alias, traineeAlias, trainerAlias, DEFAULT_TRAINING_NAME, date, minutes);
    }

    @When("{string} requests the training types")
    public void requestsTrainingTypes(String alias) {
        api.get("/training-types", context.user(alias).bearer());
    }

    @Then("a(n) {word} workload message for trainer {string} is published with {int} minutes on {string}")
    public void workloadMessageIsPublished(String action, String trainerAlias, int minutes, String date) {
        String trainerUsername = context.usernameOf(trainerAlias);
        receivedMessage = workloadQueue.nextMessageFor(trainerUsername)
                .orElseThrow(() -> new AssertionError("No workload message was published for " + trainerUsername));
        assertThat(receivedMessage.actionType()).isEqualTo(ActionType.valueOf(action));
        assertThat(receivedMessage.trainerUsername()).isEqualTo(trainerUsername);
        assertThat(receivedMessage.trainingDuration()).isEqualTo(Duration.ofMinutes(minutes));
        assertThat(receivedMessage.trainingDate()).isEqualTo(LocalDate.parse(date));
    }

    @Then("the workload message names the trainer {string} {string} with active status {word}")
    public void workloadMessageNamesTrainer(String firstName, String lastName, String active) {
        assertThat(receivedMessage).as("a workload message received earlier in the scenario").isNotNull();
        assertThat(receivedMessage.trainerFirstName()).isEqualTo(firstName);
        assertThat(receivedMessage.trainerLastName()).isEqualTo(lastName);
        assertThat(receivedMessage.isActive()).isEqualTo(Boolean.parseBoolean(active));
    }

    @Then("no workload message is published for trainer {string}")
    public void noWorkloadMessageIsPublished(String trainerAlias) {
        assertThat(workloadQueue.nextMessageFor(context.usernameOf(trainerAlias))).isEmpty();
    }

    private void addTraining(String alias, String traineeAlias, String trainerAlias, String name, String date,
                             int minutes) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("traineeUsername", context.usernameOf(traineeAlias));
        body.put("trainerUsername", context.usernameOf(trainerAlias));
        body.put("trainingName", JsonBodies.typed(name));
        body.put("trainingDate", date);
        body.put("trainingDuration", minutes);
        api.send(HttpMethod.POST, "/trainings", context.user(alias).bearer(), body);
    }
}
