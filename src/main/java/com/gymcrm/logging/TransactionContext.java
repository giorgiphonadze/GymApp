package com.gymcrm.logging;

import org.slf4j.MDC;

import java.util.UUID;
import java.util.regex.Pattern;

public final class TransactionContext {
    public static final String MDC_KEY = "transactionId";
    public static final String HTTP_HEADER = "X-Transaction-Id";
    public static final String JMS_PROPERTY = "transactionId";

    private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");

    private TransactionContext() {
    }

    public static String resolve(String candidate) {
        return candidate != null && VALID_ID.matcher(candidate).matches() ? candidate : UUID.randomUUID().toString();
    }

    public static String currentOrNew() {
        return resolve(MDC.get(MDC_KEY));
    }
}
