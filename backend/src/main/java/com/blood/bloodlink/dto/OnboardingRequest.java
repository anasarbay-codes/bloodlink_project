package com.blood.bloodlink.dto;

import com.blood.bloodlink.enums.UserMode;
import com.blood.bloodlink.exception.ApiException;
import java.util.Map;

public record OnboardingRequest(UserMode activeMode, String displayName) {
    public static OnboardingRequest parse(Map<String, Object> input) {
        if (input.keySet().stream().anyMatch(key -> !key.equals("activeMode") && !key.equals("displayName"))) {
            throw invalid();
        }
        String name = "Utilisateur";
        if (input.containsKey("displayName")) {
            if (!(input.get("displayName") instanceof String raw)) throw invalid();
            String trimmed = raw.strip();
            if (trimmed.codePointCount(0, trimmed.length()) > 120) throw invalid();
            if (!trimmed.isEmpty()) name = trimmed;
        }
        return new OnboardingRequest(mode(input.get("activeMode")), name);
    }

    static UserMode mode(Object value) {
        if (value instanceof String text) {
            try {
                return UserMode.valueOf(text);
            } catch (IllegalArgumentException ignored) {
                throw invalid();
            }
        }
        throw invalid();
    }

    static ApiException invalid() {
        return new ApiException(400, "VALIDATION_ERROR", "Requête invalide.");
    }
}
