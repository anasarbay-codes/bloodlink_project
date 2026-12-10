package com.blood.bloodlink.dto;

import com.blood.bloodlink.enums.*;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;

public final class ModerationDto {
    private ModerationDto() {}

    public record Report(long id, long reporterId, ReportTargetType targetType, long targetId, String reason,
                         ReportStatus status, Instant createdAt) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Target(long id, ReportTargetType type, String displayName, String bloodType, String city,
                         String status, Boolean moderatedHidden, AccountStatus accountStatus, Role role) {}

    public record DonorVisibility(long userId, boolean moderatedHidden) {}
    public record RequestVisibility(long id, boolean moderatedHidden) {}
    public record AccountState(long id, AccountStatus accountStatus) {}
}
