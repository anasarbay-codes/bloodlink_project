package com.blood.bloodlink.dto;

import com.blood.bloodlink.enums.UserMode;
import java.util.Map;

public record ModeRequest(UserMode activeMode) {
    public static ModeRequest parse(Map<String, Object> input) {
        if (input.size() != 1) throw OnboardingRequest.invalid();
        return new ModeRequest(OnboardingRequest.mode(input.get("activeMode")));
    }
}
