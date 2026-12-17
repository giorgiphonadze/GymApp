package com.gymcrm.workload.component.steps;

import com.gymcrm.workload.component.support.ScenarioContext;
import com.gymcrm.workload.component.support.WorkloadApiClient;
import com.gymcrm.workload.component.support.WorkloadMessageDriver;
import com.gymcrm.workload.dto.WorkloadUpdateRequest;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.jms.JMSException;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

public class WorkloadMessagingSteps {
    private static final Duration PROCESSING_TIMEOUT = Duration.ofSeconds(10);

    private final ScenarioContext context;
    private final WorkloadApiClient api;
    private final WorkloadMessageDriver messages;
    private String lastMessageId;

    public WorkloadMessagingSteps(ScenarioContext context, WorkloadApiClient api, WorkloadMessageDriver messages) {
        this.context = context;
        this.api = api;
        this.messages = messages;
    }

    @When("gym-crm publishes the workload update(s):")
    public void publishesWorkloadUpdates(List<WorkloadUpdateRequest> updates) throws JMSException {
        for (WorkloadUpdateRequest update : updates) {
            lastMessageId = messages.send(update);
        }
    }

    @When("gym-crm publishes the unreadable workload message {string}")
    public void publishesUnreadableMessage(String text) throws JMSException {
        lastMessageId = messages.sendRaw(text);
    }

    @Then("the workload of trainer {string} eventually reports {long} minutes for month {int} of {int}")
    public void workloadEventuallyReports(String username, long minutes, int month, int year) {
        await().atMost(PROCESSING_TIMEOUT).pollInSameThread().untilAsserted(() -> {
            api.getWorkload(username);
            assertThat(context.status()).isEqualTo(200);
            assertThat(context.reportedMinutes(year, month)).contains(minutes);
        });
    }

    @Then("the last message is moved to the dead letter queue with reason {string}")
    public void lastMessageIsDeadLettered(String reason) throws JMSException {
        assertThat(messages.deadLetterReason(lastMessageId)).contains(reason);
    }

    @Then("the unreadable message is moved to the broker dead letter queue as {string}")
    public void unreadableMessageIsDeadLettered(String text) throws JMSException {
        assertThat(messages.brokerDeadLetterText(lastMessageId)).contains(text);
    }
}
