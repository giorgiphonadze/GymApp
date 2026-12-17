package com.gymcrm.workload.logging;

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
}
