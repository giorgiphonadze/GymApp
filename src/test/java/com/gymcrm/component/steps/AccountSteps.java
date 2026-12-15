package com.gymcrm.component.steps;

import com.gymcrm.component.support.GymApiClient;
import com.gymcrm.component.support.GymResources;
import com.gymcrm.component.support.RegisteredUser;
import com.gymcrm.component.support.ScenarioContext;
import com.gymcrm.domain.UserType;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.HttpMethod;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

public class AccountSteps {
    private static final String WRONG_PASSWORD = "wrong-password-";

    private final ScenarioContext context;
    private final GymApiClient api;

    public AccountSteps(ScenarioContext context, GymApiClient api) {
        this.context = context;
        this.api = api;
    }

    @Given("a registered trainee {string} named {string} {string}")
    public void registeredTrainee(String alias, String firstName, String lastName) {
        register(alias, UserType.TRAINEE, Map.of("firstName", firstName, "lastName", lastName));
    }

    @Given("a registered trainer {string} named {string} {string} specialized in {string}")
    public void registeredTrainer(String alias, String firstName, String lastName, String specialization) {
        register(alias, UserType.TRAINER,
                Map.of("firstName", firstName, "lastName", lastName, "specialization", specialization));
    }

    @Given("{string} is logged in")
    public void isLoggedIn(String alias) {
        RegisteredUser user = context.user(alias);
        login(user.username(), user.password());
        assertThat(context.status()).as("login of %s", alias).isEqualTo(200);
        context.remember(alias, user.withToken(context.field("token")));
    }

    @Given("{string} failed to log in {int} time(s)")
    public void failedToLogIn(String alias, int attempts) {
        String username = context.user(alias).username();
        for (int attempt = 0; attempt < attempts; attempt++) {
            login(username, WRONG_PASSWORD + attempt);
            assertThat(context.status()).as("failed login attempt %d", attempt + 1).isEqualTo(401);
        }
    }

    @When("{string} logs in with the registered password")
    public void logsInWithRegisteredPassword(String alias) {
        RegisteredUser user = context.user(alias);
        login(user.username(), user.password());
    }

    @When("a user logs in as {string} with password {string}")
    public void logsInAs(String alias, String password) {
        login(context.usernameOf(alias), password);
    }

    @When("{string} logs out")
    public void logsOut(String alias) {
        api.send(HttpMethod.POST, "/auth/logout", context.user(alias).bearer(), null);
    }

    @When("{string} changes the password to {string}")
    public void changesPassword(String alias, String newPassword) {
        RegisteredUser user = context.user(alias);
        changePassword(user, user.username(), user.password(), newPassword);
    }

    @When("{string} changes the password from {string} to {string}")
    public void changesPasswordFrom(String alias, String oldPassword, String newPassword) {
        RegisteredUser user = context.user(alias);
        changePassword(user, user.username(), oldPassword, newPassword);
    }

    @When("{string} changes the password of {string} to {string}")
    public void changesPasswordOf(String alias, String targetAlias, String newPassword) {
        RegisteredUser target = context.user(targetAlias);
        changePassword(context.user(alias), target.username(), target.password(), newPassword);
    }

    @When("{string} requests the {role} profile of {string} using a tampered token")
    public void requestsProfileWithTamperedToken(String alias, UserType role, String targetAlias) {
        api.get(GymResources.profile(role, context.usernameOf(targetAlias)), context.user(alias).bearer() + "tampered");
    }

    @When("{string} requests the {role} profile of {string} using a malformed token")
    public void requestsProfileWithMalformedToken(String alias, UserType role, String targetAlias) {
        api.get(GymResources.profile(role, context.usernameOf(targetAlias)), "Bearer not-a-jwt");
    }

    @When("{string} requests the {role} profile of {string} using basic authentication")
    public void requestsProfileWithBasicAuthentication(String alias, UserType role, String targetAlias) {
        RegisteredUser user = context.user(alias);
        String credentials = Base64.getEncoder()
                .encodeToString((user.username() + ":" + user.password()).getBytes(StandardCharsets.UTF_8));
        api.get(GymResources.profile(role, context.usernameOf(targetAlias)), "Basic " + credentials);
    }

    @Then("the issued token grants access to the trainee profile of {string}")
    public void issuedTokenGrantsAccess(String alias) {
        String token = context.field("token");
        api.get(GymResources.profile(UserType.TRAINEE, context.usernameOf(alias)), "Bearer " + token);
        assertThat(context.status()).isEqualTo(200);
    }

    @Then("{string} can log in with password {string}")
    public void canLogInWithPassword(String alias, String password) {
        login(context.user(alias).username(), password);
        assertThat(context.status()).isEqualTo(200);
    }

    @Then("{string} can log in with the registered password")
    public void canLogInWithRegisteredPassword(String alias) {
        logsInWithRegisteredPassword(alias);
        assertThat(context.status()).isEqualTo(200);
    }

    @Then("{string} cannot log in with the registered password")
    public void cannotLogInWithRegisteredPassword(String alias) {
        logsInWithRegisteredPassword(alias);
        assertThat(context.status()).isEqualTo(401);
    }

    private void register(String alias, UserType type, Map<String, String> body) {
        api.send(HttpMethod.POST, GymResources.collection(type), null, body);
        assertThat(context.status()).as("registration of %s: %s", alias, context.body()).isEqualTo(201);
        context.remember(alias, new RegisteredUser(context.field("username"), context.field("password"),
                context.field("token"), type));
    }

    private void login(String username, String password) {
        api.send(HttpMethod.POST, "/auth/login", null, Map.of("username", username, "password", password));
    }

    private void changePassword(RegisteredUser actor, String username, String oldPassword, String newPassword) {
        api.send(HttpMethod.PUT, "/auth/password", actor.bearer(),
                Map.of("username", username, "oldPassword", oldPassword, "newPassword", newPassword));
    }
}
