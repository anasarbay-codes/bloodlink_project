package com.blood.bloodlink.dto;

import com.blood.bloodlink.entity.User;
import com.blood.bloodlink.enums.*;
import java.time.Instant;

public record UserResponse(long id, String displayName, Role role, UserMode activeMode,
                           AccountStatus accountStatus, Instant createdAt) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getDisplayName(), user.getRole(),
                user.getActiveMode(), user.getAccountStatus(), user.getCreatedAt());
    }
}
