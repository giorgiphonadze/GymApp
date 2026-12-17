package com.gymcrm.component.support;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.ResponseEntity;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * State shared by the step definitions of one scenario: users known by their Gherkin alias and the last response.
 */
public class ScenarioContext {
    private static final Pattern ALIAS_PLACEHOLDER = Pattern.compile("\\{(\\w+)}");

    private final Map<String, RegisteredUser> users = new HashMap<>();
    private ResponseEntity<String> lastResponse;

    public void remember(String alias, RegisteredUser user) {
        users.put(alias, user);
    }

    public RegisteredUser user(String alias) {
        RegisteredUser user = users.get(alias);
        if (user == null) {
            throw new IllegalStateException("No user is registered under the alias '" + alias + "'");
        }
        return user;
    }

    public String usernameOf(String alias) {
        RegisteredUser user = users.get(alias);
        return user == null ? alias : user.username();
    }

    public List<String> usernamesOf(String commaSeparatedAliases) {
        if (commaSeparatedAliases.isBlank()) {
            return List.of();
        }
        return Arrays.stream(commaSeparatedAliases.split(","))
                .map(String::trim)
                .map(this::usernameOf)
                .toList();
    }

    public String resolvePath(String path) {
        return ALIAS_PLACEHOLDER.matcher(path).replaceAll(match -> usernameOf(match.group(1)));
    }

    void setLastResponse(ResponseEntity<String> response) {
        this.lastResponse = response;
    }

    public ResponseEntity<String> lastResponse() {
        return Objects.requireNonNull(lastResponse, "No request has been sent in this scenario");
    }

    public int status() {
        return lastResponse().getStatusCode().value();
    }

    public String body() {
        return Objects.requireNonNullElse(lastResponse().getBody(), "");
    }

    public <T> T field(String path) {
        return JsonPath.read(body(), path.startsWith("[") ? "$" + path : "$." + path);
    }
}
