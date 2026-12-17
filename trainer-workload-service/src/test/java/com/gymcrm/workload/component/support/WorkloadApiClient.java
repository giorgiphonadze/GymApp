package com.gymcrm.workload.component.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Calls the running trainer-workload-service over HTTP and records every response in the {@link ScenarioContext}.
 */
public class WorkloadApiClient {
    private static final Logger log = LoggerFactory.getLogger(WorkloadApiClient.class);
    private static final String WORKLOADS = "/api/trainer-workloads";

    private final RestClient restClient;
    private final ScenarioContext context;

    public WorkloadApiClient(String baseUrl, ScenarioContext context) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new JdkClientHttpRequestFactory())
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> { })
                .build();
        this.context = context;
    }

    public ResponseEntity<String> getWorkload(String username) {
        return send(HttpMethod.GET, WORKLOADS + "/" + username);
    }

    public ResponseEntity<String> search(String query) {
        return send(HttpMethod.GET, WORKLOADS + query);
    }

    public ResponseEntity<String> send(HttpMethod method, String path) {
        ResponseEntity<String> response = restClient.method(method).uri(path).retrieve().toEntity(String.class);
        log.debug("{} {} -> {}", method, path, response.getStatusCode().value());
        context.setLastResponse(response);
        return response;
    }
}
