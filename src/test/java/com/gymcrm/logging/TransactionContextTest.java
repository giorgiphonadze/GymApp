package com.gymcrm.logging;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.MDC;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

class TransactionContextTest {

    @Test
    void validCandidateIsKept() {
        assertEquals("abc-123", TransactionContext.resolve("abc-123"));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"with space", "line\nbreak", "0123456789012345678901234567890123456789012345678901234567890123456789"})
    void missingOrUnsafeCandidateIsReplacedWithUuid(String candidate) {
        assertDoesNotThrow(() -> UUID.fromString(TransactionContext.resolve(candidate)));
    }

    @Test
    void currentTransactionIdIsTakenFromLoggingContext() {
        try (var ignored = MDC.putCloseable(TransactionContext.MDC_KEY, "tx-1")) {
            assertEquals("tx-1", TransactionContext.currentOrNew());
        }
    }
}
