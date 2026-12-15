package com.gymcrm.integration.support;

import java.util.LinkedHashMap;
import java.util.Map;

public class GymCrmClient {
    private final HttpJsonClient http = new HttpJsonClient(TestEnvironment.current().gymCrmUrl());

    public HttpResult registerTrainee(String firstName, String lastName) {
        return http.send("POST", "/trainees", null, Map.of("firstName", firstName, "lastName", lastName));
    }

    public HttpResult registerTrainer(String firstName, String lastName, String specialization) {
        return http.send("POST", "/trainers", null,
                Map.of("firstName", firstName, "lastName", lastName, "specialization", specialization));
    }

    public HttpResult addTraining(String token, String traineeUsername, String trainerUsername, String date,
                                  int minutes) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("traineeUsername", traineeUsername);
        body.put("trainerUsername", trainerUsername);
        body.put("trainingName", "Session on " + date);
        body.put("trainingDate", date);
        body.put("trainingDuration", minutes);
        return http.send("POST", "/trainings", token, body);
    }

    public HttpResult deleteTrainee(String token, String username) {
        return http.send("DELETE", "/trainees/" + username, token, null);
    }

    public HttpResult setTrainerActive(String token, String username, boolean active) {
        return http.send("PATCH", "/trainers/" + username + "/active", token,
                Map.of("username", username, "isActive", active));
    }
}
