package com.gymcrm.component.support;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Builds JSON request bodies from Gherkin tables. Empty cells are left out of the body, {@value #BLANK} becomes an
 * empty string, and booleans and whole numbers are sent with their JSON type.
 */
public final class JsonBodies {
    public static final String BLANK = "[blank]";
    private static final Pattern WHOLE_NUMBER = Pattern.compile("-?\\d+");

    private JsonBodies() {
    }

    public static Map<String, Object> from(Map<String, String> table) {
        Map<String, Object> body = new LinkedHashMap<>();
        table.forEach((key, value) -> {
            if (value != null) {
                body.put(key, typed(value));
            }
        });
        return body;
    }

    public static Object typed(String value) {
        if (BLANK.equals(value)) {
            return "";
        }
        if ("true".equals(value) || "false".equals(value)) {
            return Boolean.valueOf(value);
        }
        return WHOLE_NUMBER.matcher(value).matches() ? Long.valueOf(value) : value;
    }
}
