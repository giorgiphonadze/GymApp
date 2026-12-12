package com.gymcrm.workload.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.slf4j.event.Level;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class TransactionLoggingFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(TransactionLoggingFilter.class);
    private static final String ACTUATOR_PATH = "/actuator";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith(ACTUATOR_PATH);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String transactionId = TransactionContext.resolve(request.getHeader(TransactionContext.HTTP_HEADER));
        response.setHeader(TransactionContext.HTTP_HEADER, transactionId);
        long startedAt = System.nanoTime();
        MDC.put(TransactionContext.MDC_KEY, transactionId);
        try {
            log.info("Transaction started: {} {}", request.getMethod(), request.getRequestURI());
            chain.doFilter(request, response);
            log.atLevel(levelOf(response.getStatus())).log("Transaction completed: {} {} -> {} in {} ms",
                    request.getMethod(), request.getRequestURI(), response.getStatus(), elapsedMillis(startedAt));
        } catch (IOException | ServletException | RuntimeException e) {
            log.error("Transaction failed: {} {} after {} ms",
                    request.getMethod(), request.getRequestURI(), elapsedMillis(startedAt), e);
            throw e;
        } finally {
            MDC.remove(TransactionContext.MDC_KEY);
        }
    }

    private static Level levelOf(int status) {
        if (status >= 500) {
            return Level.ERROR;
        }
        return status >= 400 ? Level.WARN : Level.INFO;
    }

    private static long elapsedMillis(long startedAt) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt);
    }
}
