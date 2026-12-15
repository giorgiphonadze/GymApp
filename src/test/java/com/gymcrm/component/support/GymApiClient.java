package com.gymcrm.component.support;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Calls the running gym-crm component over HTTP and records every response in the {@link ScenarioContext}.
 */
public class GymApiClient {
    private static final Logger log = LoggerFactory.getLogger(GymApiClient.class);

    private final RestClient restClient;
    private final ScenarioContext context;

    public GymApiClient(String baseUrl, ScenarioContext context) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(new JdkClientHttpRequestFactory())
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> { })
                .build();
        this.context = context;
    }

    public ResponseEntity<String> send(HttpMethod method, String path, String authorization, Object body) {
        RestClient.RequestBodySpec request = restClient.method(method).uri(path);
        if (authorization != null) {
            request.header(HttpHeaders.AUTHORIZATION, authorization);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON).body(body);
        }
        ResponseEntity<String> response = request.retrieve().toEntity(String.class);
        log.debug("{} {} -> {}", method, path, response.getStatusCode().value());
        context.setLastResponse(response);
        return response;
    }

    public ResponseEntity<String> get(String path, String authorization) {
        return send(HttpMethod.GET, path, authorization, null);
    }
}
