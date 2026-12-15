package com.gymcrm.integration.support;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class WorkloadServiceClient {
    private static final String WORKLOADS = "/api/trainer-workloads";

    private final HttpJsonClient http = new HttpJsonClient(TestEnvironment.current().workloadServiceUrl());

    public HttpResult getWorkload(String trainerUsername) {
        return http.get(WORKLOADS + "/" + trainerUsername, null);
    }

    public HttpResult search(String firstName, String lastName) {
        return http.get(WORKLOADS + "?firstName=" + encode(firstName) + "&lastName=" + encode(lastName), null);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
