package com.gymcrm.integration.support;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * State shared by the step definitions of one scenario: gym-crm users known by their Gherkin alias and the last
 * gym-crm response.
 */
public class ScenarioState {
    private final Map<String, GymUser> users = new HashMap<>();
    private HttpResult lastGymResponse;

    public void remember(String alias, GymUser user) {
        users.put(alias, user);
    }

    public GymUser user(String alias) {
        GymUser user = users.get(alias);
        if (user == null) {
            throw new IllegalStateException("No gym-crm user is registered under the alias '" + alias + "'");
        }
        return user;
    }

    public void setLastGymResponse(HttpResult response) {
        this.lastGymResponse = response;
    }

    public HttpResult lastGymResponse() {
        return Objects.requireNonNull(lastGymResponse, "No request has been sent to gym-crm in this scenario");
    }

    public record GymUser(String username, String token, String firstName, String lastName) {
    }
}
