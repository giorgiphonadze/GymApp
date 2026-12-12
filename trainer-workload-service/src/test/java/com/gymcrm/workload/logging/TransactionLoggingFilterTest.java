package com.gymcrm.workload.logging;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TransactionLoggingFilterTest {

    private final TransactionLoggingFilter filter = new TransactionLoggingFilter();
    private final MockHttpServletResponse response = new MockHttpServletResponse();
    private final AtomicReference<String> idSeenByChain = new AtomicReference<>();
    private final FilterChain recordingChain = (req, res) -> idSeenByChain.set(MDC.get(TransactionContext.MDC_KEY));

    private static MockHttpServletRequest request(String uri) {
        return new MockHttpServletRequest("GET", uri);
    }

    @Test
    void incomingTransactionIdIsReusedAndEchoedBack() throws Exception {
        MockHttpServletRequest request = request("/api/trainer-workloads/Jane.Doe");
        request.addHeader(TransactionContext.HTTP_HEADER, "tx-123");

        filter.doFilter(request, response, recordingChain);

        assertEquals("tx-123", idSeenByChain.get());
        assertEquals("tx-123", response.getHeader(TransactionContext.HTTP_HEADER));
        assertNull(MDC.get(TransactionContext.MDC_KEY));
    }

    @Test
    void unsafeTransactionIdIsReplacedWithGeneratedOne() throws Exception {
        MockHttpServletRequest request = request("/api/trainer-workloads/Jane.Doe");
        request.addHeader(TransactionContext.HTTP_HEADER, "forged\nlog line");

        filter.doFilter(request, response, recordingChain);

        assertDoesNotThrow(() -> UUID.fromString(idSeenByChain.get()));
    }

    @Test
    void errorResponseIsStillCompletedAndContextCleared() throws Exception {
        FilterChain notFoundChain = (req, res) -> response.setStatus(404);

        filter.doFilter(request("/api/trainer-workloads/nobody"), response, notFoundChain);

        assertEquals(404, response.getStatus());
        assertNull(MDC.get(TransactionContext.MDC_KEY));
    }

    @Test
    void failingRequestIsRethrownAndContextCleared() {
        FilterChain failingChain = (req, res) -> {
            throw new IllegalStateException("boom");
        };

        assertThrows(IllegalStateException.class,
                () -> filter.doFilter(request("/api/trainer-workloads"), response, failingChain));
        assertNull(MDC.get(TransactionContext.MDC_KEY));
    }

    @Test
    void actuatorRequestsAreNotTracked() throws Exception {
        filter.doFilter(request("/actuator/health"), response, recordingChain);

        assertNull(idSeenByChain.get());
    }
}
