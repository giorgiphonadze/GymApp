package com.gymcrm.integration.steps;

import com.fasterxml.jackson.databind.JsonNode;
import com.gymcrm.integration.support.GymCrmClient;
import com.gymcrm.integration.support.HttpResult;
import com.gymcrm.integration.support.ScenarioState;
import com.gymcrm.integration.support.ScenarioState.GymUser;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class GymCrmSteps {
    private final ScenarioState state;
    private final GymCrmClient gymCrm;

    public GymCrmSteps(ScenarioState state, GymCrmClient gymCrm) {
        this.state = state;
        this.gymCrm = gymCrm;
    }

    @Given("a trainer {string} named {string} {string} specialized in {string} is registered in gym-crm")
    public void trainerIsRegistered(String alias, String firstName, String lastName, String specialization) {
        remember(alias, firstName, lastName, gymCrm.registerTrainer(firstName, lastName, specialization));
    }

    @Given("a trainee {string} named {string} {string} is registered in gym-crm")
    public void traineeIsRegistered(String alias, String firstName, String lastName) {
        remember(alias, firstName, lastName, gymCrm.registerTrainee(firstName, lastName));
    }

    @Given("{string} booked a training with {string} on {string} lasting {int} minutes")
    public void bookedTraining(String traineeAlias, String trainerAlias, String date, int minutes) {
        booksTraining(traineeAlias, trainerAlias, date, minutes);
        gymCrmAccepts();
    }

    @When("{string} books a training with {string} on {string} lasting {int} minutes")
    public void booksTraining(String traineeAlias, String trainerAlias, String date, int minutes) {
        GymUser trainee = state.user(traineeAlias);
        state.setLastGymResponse(gymCrm.addTraining(trainee.token(), trainee.username(),
                state.user(trainerAlias).username(), date, minutes));
    }

    @When("{string} books the following trainings with {string}:")
    public void booksTrainings(String traineeAlias, String trainerAlias, List<Map<String, String>> trainings) {
        for (Map<String, String> training : trainings) {
            bookedTraining(traineeAlias, trainerAlias, training.get("date"), Integer.parseInt(training.get("minutes")));
        }
    }

    @When("{string} tries to book a training for {string} with {string} on {string} lasting {int} minutes")
    public void triesToBookTrainingFor(String alias, String traineeAlias, String trainerAlias, String date,
                                       int minutes) {
        state.setLastGymResponse(gymCrm.addTraining(state.user(alias).token(), state.user(traineeAlias).username(),
                state.user(trainerAlias).username(), date, minutes));
    }

    @When("an anonymous client books a training for {string} with {string} on {string} lasting {int} minutes")
    public void anonymousClientBooksTraining(String traineeAlias, String trainerAlias, String date, int minutes) {
        state.setLastGymResponse(gymCrm.addTraining(null, state.user(traineeAlias).username(),
                state.user(trainerAlias).username(), date, minutes));
    }

    @When("{string} deletes the trainee profile in gym-crm")
    public void deletesTraineeProfile(String alias) {
        GymUser trainee = state.user(alias);
        state.setLastGymResponse(gymCrm.deleteTrainee(trainee.token(), trainee.username()));
    }

    @When("{string} deactivates the trainer profile in gym-crm")
    public void deactivatesTrainerProfile(String alias) {
        GymUser trainer = state.user(alias);
        state.setLastGymResponse(gymCrm.setTrainerActive(trainer.token(), trainer.username(), false));
    }

    @Then("gym-crm accepts the request")
    public void gymCrmAccepts() {
        HttpResult response = state.lastGymResponse();
        assertThat(response.status()).as("gym-crm response %s", response.body()).isEqualTo(200);
    }

    @Then("gym-crm rejects the request with status {int}")
    public void gymCrmRejects(int status) {
        HttpResult response = state.lastGymResponse();
        assertThat(response.status()).as("gym-crm response %s", response.body()).isEqualTo(status);
    }

    private void remember(String alias, String firstName, String lastName, HttpResult registration) {
        assertThat(registration.status()).as("registration of %s: %s", alias, registration.body()).isEqualTo(201);
        JsonNode body = registration.json();
        state.remember(alias, new GymUser(body.get("username").asText(), body.get("token").asText(),
                firstName, lastName));
    }
}
