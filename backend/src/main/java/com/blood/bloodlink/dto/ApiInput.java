package com.blood.bloodlink.dto;

import com.blood.bloodlink.exception.ApiException;
import java.math.BigInteger;
import java.util.Map;
import java.util.Set;

public final class ApiInput {
    private static final long MAX_ID = 9_007_199_254_740_991L;

    private ApiInput() {}

    public static void fields(Map<String, ?> body, String... names) {
        if (!Set.of(names).containsAll(body.keySet())) throw invalid();
    }

    public static Boolean optionalBoolean(Map<String, ?> body, String name) {
        if (!body.containsKey(name)) return null;
        return requiredBoolean(body, name);
    }

    public static boolean requiredBoolean(Map<String, ?> body, String name) {
        if (body.get(name) instanceof Boolean value) return value;
        throw invalid();
    }

    public static String text(Object input, int max, boolean required) {
        if (input == null && !required) return null;
        if (!(input instanceof String raw)) throw invalid();
        String value = raw.strip();
        if (value.isEmpty() && !required) return null;
        if (value.isEmpty() || value.codePointCount(0, value.length()) > max) throw invalid();
        return value;
    }

    public static <T extends Enum<T>> T enumValue(Object input, Class<T> type) {
        if (!(input instanceof String value)) throw invalid();
        try {
            return Enum.valueOf(type, value.strip());
        } catch (IllegalArgumentException ex) {
            throw invalid();
        }
    }

    public static long pathId(String input) {
        if (!input.matches("[0-9]+")) throw invalid();
        try {
            return checkedId(Long.parseLong(input));
        } catch (NumberFormatException ex) {
            throw invalid();
        }
    }

    public static long bodyId(Object input) {
        if (input instanceof Integer value) return checkedId(value);
        if (input instanceof Long value) return checkedId(value);
        if (input instanceof BigInteger value && value.bitLength() <= 53) return checkedId(value.longValue());
        throw invalid();
    }

    private static long checkedId(long id) {
        if (id < 1 || id > MAX_ID) throw invalid();
        return id;
    }

    public static ApiException invalid() {
        return new ApiException(400, "VALIDATION_ERROR", "Requête invalide.");
    }
}
