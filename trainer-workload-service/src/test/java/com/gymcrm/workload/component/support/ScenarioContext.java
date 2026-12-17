package com.gymcrm.workload.component.support;

import com.jayway.jsonpath.JsonPath;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class ScenarioContext {
    private ResponseEntity<String> lastResponse;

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

    public Optional<Long> reportedMinutes(int year, int month) {
        Map<String, Map<String, Number>> minutes = field("minutesByYearAndMonth");
        return Optional.ofNullable(minutes.get(String.valueOf(year)))
                .map(months -> months.get(String.valueOf(month)))
                .map(Number::longValue);
    }
}
