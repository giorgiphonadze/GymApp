package com.gymcrm.component.steps;

import com.gymcrm.component.support.GymApiClient;
import com.gymcrm.component.support.GymResources;
import com.gymcrm.component.support.JsonBodies;
import com.gymcrm.component.support.RegisteredUser;
import com.gymcrm.component.support.ScenarioContext;
import com.gymcrm.domain.UserType;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.HttpMethod;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class ProfileSteps {
    private final ScenarioContext context;
    private final GymApiClient api;

    public ProfileSteps(ScenarioContext context, GymApiClient api) {
        this.context = context;
        this.api = api;
    }

    @When("a new {role} registers with:")
    public void registersWith(UserType role, DataTable details) {
        api.send(HttpMethod.POST, GymResources.collection(role), null, JsonBodies.from(details.asMap()));
    }

    @When("{string} requests the {role} profile of {string}")
    public void requestsProfile(String alias, UserType role, String targetAlias) {
        api.get(GymResources.profile(role, context.usernameOf(targetAlias)), context.user(alias).bearer());
    }

    @When("{string} updates the {role} profile with:")
    public void updatesProfile(String alias, UserType role, DataTable changes) {
        RegisteredUser user = context.user(alias);
        Map<String, Object> body = JsonBodies.from(changes.asMap());
        body.put("username", user.username());
        api.send(HttpMethod.PUT, GymResources.profile(role, user.username()), user.bearer(), body);
    }

    @When("{string} deletes the trainee profile of {string}")
    public void deletesTraineeProfile(String alias, String targetAlias) {
        api.send(HttpMethod.DELETE, GymResources.profile(UserType.TRAINEE, context.usernameOf(targetAlias)),
                context.user(alias).bearer(), null);
    }

    @When("{string} requests the {role} trainings")
    public void requestsTrainings(String alias, UserType role) {
        RegisteredUser user = context.user(alias);
        api.get(GymResources.profile(role, user.username()) + "/trainings", user.bearer());
    }

    @When("{string} requests the {role} trainings with filters:")
    public void requestsTrainingsWithFilters(String alias, UserType role, DataTable filters) {
        RegisteredUser user = context.user(alias);
        UriComponentsBuilder uri = UriComponentsBuilder.fromPath(GymResources.profile(role, user.username()) + "/trainings");
        filters.asMap().forEach(uri::queryParam);
        api.get(uri.toUriString(), user.bearer());
    }

    @When("{string} sets the {role} active status to {word}")
    public void setsActiveStatus(String alias, UserType role, String active) {
        RegisteredUser user = context.user(alias);
        api.send(HttpMethod.PATCH, GymResources.profile(role, user.username()) + "/active", user.bearer(),
                Map.of("username", user.username(), "isActive", Boolean.parseBoolean(active)));
    }

    @When("{string} sends a {role} activation request without a status")
    public void sendsActivationRequestWithoutStatus(String alias, UserType role) {
        RegisteredUser user = context.user(alias);
        api.send(HttpMethod.PATCH, GymResources.profile(role, user.username()) + "/active", user.bearer(),
                Map.of("username", user.username()));
    }

    @Then("the response contains a generated password of {int} characters")
    public void responseContainsGeneratedPassword(int length) {
        assertThat(context.<String>field("password")).hasSize(length).isAlphanumeric();
    }

    @Then("the response username differs from the username of {string}")
    public void responseUsernameDiffersFrom(String alias) {
        assertThat(context.<String>field("username")).isNotEqualTo(context.user(alias).username());
    }
}
