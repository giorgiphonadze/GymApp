package com.gymcrm.component.steps;

import com.gymcrm.component.support.GymApiClient;
import com.gymcrm.component.support.ScenarioContext;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.http.HttpMethod;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

public class HttpSteps {
    private final ScenarioContext context;
    private final GymApiClient api;

    public HttpSteps(ScenarioContext context, GymApiClient api) {
        this.context = context;
        this.api = api;
    }

    @When("an anonymous client sends a {word} request to {string}")
    public void anonymousRequest(String method, String path) {
        api.send(HttpMethod.valueOf(method), path, null, null);
    }

    @When("an anonymous client sends a {word} request to {string} with body {string}")
    public void anonymousRequestWithBody(String method, String path, String body) {
        api.send(HttpMethod.valueOf(method), path, null, body);
    }

    @When("{string} sends a {word} request to {string}")
    public void authenticatedRequest(String alias, String method, String path) {
        api.send(HttpMethod.valueOf(method), context.resolvePath(path), context.user(alias).bearer(), null);
    }

    @When("{string} sends a {word} request to {string} with body {string}")
    public void authenticatedRequestWithBody(String alias, String method, String path, String body) {
        api.send(HttpMethod.valueOf(method), context.resolvePath(path), context.user(alias).bearer(), body);
    }

    @Then("the response status is {int}")
    public void responseStatusIs(int expected) {
        assertThat(context.status()).as("status of response %s", context.body()).isEqualTo(expected);
    }

    @Then("the response body is {string}")
    public void responseBodyIs(String expected) {
        assertThat(context.body()).isEqualTo(expected);
    }

    @Then("the response body contains {string}")
    public void responseBodyContains(String expected) {
        assertThat(context.body()).contains(expected);
    }

    @Then("the response header {string} is {string}")
    public void responseHeaderIs(String header, String expected) {
        assertThat(context.lastResponse().getHeaders().getFirst(header)).isEqualTo(expected);
    }

    @Then("the response field {string} is {string}")
    public void responseFieldIs(String path, String expected) {
        assertThat(String.valueOf((Object) context.field(path))).isEqualTo(expected);
    }

    @Then("the response field {string} starts with {string}")
    public void responseFieldStartsWith(String path, String prefix) {
        assertThat(context.<String>field(path)).startsWith(prefix);
    }

    @Then("the response field {string} is the username of {string}")
    public void responseFieldIsUsernameOf(String path, String alias) {
        assertThat(context.<String>field(path)).isEqualTo(context.usernameOf(alias));
    }

    @Then("the response field {string} contains {int} item(s)")
    public void responseFieldContainsItems(String path, int count) {
        assertThat(context.<List<?>>field(path)).hasSize(count);
    }

    @Then("the response contains {int} item(s)")
    public void responseContainsItems(int count) {
        assertThat(context.<List<?>>field("[*]")).hasSize(count);
    }
}
