package org.roly.personalaccountant.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

public class Utils {

    private static final int MAX_LENGTH = 255;

    private Utils() {
    }

    public static String initCap(String input) {
        if (input == null || input.isEmpty()) {
            return input;
        }
        return input.substring(0, 1).toUpperCase() + input.substring(1).toLowerCase();
    }

    public static void validateStringFields(Map<String, String> fields) {
        fields.entrySet().stream()
                .filter(entry -> entry.getValue() == null
                        || entry.getValue().isEmpty()
                        || entry.getValue().isBlank()
                        || entry.getValue().length() > MAX_LENGTH
                ).findFirst()
                .ifPresent(entry -> {
                    throw new IllegalArgumentException(
                            entry.getKey() + " must be specified and contain at most " + MAX_LENGTH + " characters");
                });
    }

    public static void validateStringFieldsOnLength(Map<String, String> fields) {
        fields.entrySet().stream()
                .filter(entry -> entry.getValue() != null
                        && entry.getValue().length() > MAX_LENGTH
                ).findFirst()
                .ifPresent(entry -> {
                    throw new IllegalArgumentException(
                            entry.getKey() + " must have at most " + MAX_LENGTH + " characters");
                });
    }

    public static Map<String, String> map(Object... kvs) {
        Map<String, String> map = new HashMap<>();

        for (int i = 0; i < kvs.length; i += 2) {
            map.put((String) kvs[i], (String) kvs[i + 1]);
        }

        return map;
    }

    public static BigDecimal normalizeMoney(BigDecimal value) {
        if (value == null) {
            throw new IllegalArgumentException("Money value must be specified");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Can't add a negative money value: " + value);
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static void validateNumberFields(String field, double value) {
        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException("Can't add a negative or non existent number: " + value + " to the field " + field);
        }
    }

}
