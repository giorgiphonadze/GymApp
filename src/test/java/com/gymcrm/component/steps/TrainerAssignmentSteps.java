package com.gymcrm.component.steps;

import com.gymcrm.component.support.GymApiClient;
import com.gymcrm.component.support.RegisteredUser;
import com.gymcrm.component.support.ScenarioContext;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.HttpMethod;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class TrainerAssignmentSteps {
    private final ScenarioContext context;
    private final GymApiClient api;

    public TrainerAssignmentSteps(ScenarioContext context, GymApiClient api) {
        this.context = context;
        this.api = api;
    }

    @Given("{string} has the trainers {string} assigned")
    public void hasTrainersAssigned(String alias, String trainerAliases) {
        assignsTrainers(alias, trainerAliases);
        assertThat(context.status()).as("trainer assignment: %s", context.body()).isEqualTo(200);
    }

    @When("{string} assigns the trainers {string}")
    public void assignsTrainers(String alias, String trainerAliases) {
        RegisteredUser trainee = context.user(alias);
        api.send(HttpMethod.PUT, "/trainees/" + trainee.username() + "/trainers", trainee.bearer(),
                context.usernamesOf(trainerAliases));
    }

    @When("{string} requests the unassigned trainers")
    public void requestsUnassignedTrainers(String alias) {
        RegisteredUser trainee = context.user(alias);
        api.get("/trainees/" + trainee.username() + "/unassigned-trainers", trainee.bearer());
    }

    @Then("the response lists exactly the trainers {string}")
    public void responseListsExactlyTrainers(String trainerAliases) {
        assertThat(listedUsernames()).containsExactlyInAnyOrderElementsOf(context.usernamesOf(trainerAliases));
    }

    @Then("the response includes the trainer {string}")
    public void responseIncludesTrainer(String trainerAlias) {
        assertThat(listedUsernames()).contains(context.usernameOf(trainerAlias));
    }

    @Then("the response does not include the trainer {string}")
    public void responseDoesNotIncludeTrainer(String trainerAlias) {
        assertThat(listedUsernames()).doesNotContain(context.usernameOf(trainerAlias));
    }

    private List<String> listedUsernames() {
        return context.field("[*].username");
    }
}
