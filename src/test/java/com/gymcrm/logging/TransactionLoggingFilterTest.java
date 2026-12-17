package com.gymcrm.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
    void incomingTransactionIdIsReusedForLoggingAndEchoedBack() throws Exception {
        MockHttpServletRequest request = request("/trainers/Jane.Doe");
        request.addHeader(TransactionContext.HTTP_HEADER, "tx-123");

        filter.doFilter(request, response, recordingChain);

        assertEquals("tx-123", idSeenByChain.get());
        assertEquals("tx-123", response.getHeader(TransactionContext.HTTP_HEADER));
    }

    @Test
    void transactionIdIsGeneratedWhenTheRequestHasNone() throws Exception {
        filter.doFilter(request("/trainers/Jane.Doe"), response, recordingChain);

        assertNotNull(idSeenByChain.get());
        assertEquals(idSeenByChain.get(), response.getHeader(TransactionContext.HTTP_HEADER));
    }

    @Test
    void unsafeIncomingTransactionIdIsReplaced() throws Exception {
        MockHttpServletRequest request = request("/trainers");
        request.addHeader(TransactionContext.HTTP_HEADER, "forged\nlog line");

        filter.doFilter(request, response, recordingChain);

        assertNotEquals("forged\nlog line", idSeenByChain.get());
    }

    @Test
    void transactionIdIsRemovedFromTheLoggingContextAfterTheRequest() throws Exception {
        filter.doFilter(request("/trainers"), response, recordingChain);

        assertNull(MDC.get(TransactionContext.MDC_KEY));
    }

    @Test
    void failingRequestIsRethrownAndContextIsCleared() {
        FilterChain failingChain = (req, res) -> {
            throw new ServletException("boom");
        };

        assertThrows(ServletException.class, () -> filter.doFilter(request("/trainers"), response, failingChain));
        assertNull(MDC.get(TransactionContext.MDC_KEY));
    }

    @Test
    void actuatorRequestsAreNotTracked() throws Exception {
        filter.doFilter(request("/actuator/health"), response, recordingChain);

        assertNull(idSeenByChain.get());
        assertNull(response.getHeader(TransactionContext.HTTP_HEADER));
    }
}
