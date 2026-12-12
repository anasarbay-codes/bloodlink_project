package com.blood.bloodlink.dto;

import com.blood.bloodlink.entity.Interaction;
import com.blood.bloodlink.entity.InteractionContactShare;
import com.blood.bloodlink.entity.User;
import com.blood.bloodlink.enums.InteractionStatus;
import com.blood.bloodlink.enums.InteractionType;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.springframework.util.MultiValueMap;

public final class InteractionDto {
    private InteractionDto() {}

    public record InteractionWrite(InteractionType type, Long receiverId, Long bloodRequestId, String message) {
        public static InteractionWrite parse(Map<String, ?> body) {
            var type = ApiInput.enumValue(body.get("type"), InteractionType.class);
            String message = ApiInput.text(body.get("message"), 500, false);
            if (type == InteractionType.OFFER) {
                ApiInput.fields(body, "type", "bloodRequestId", "message");
                return new InteractionWrite(type, null, ApiInput.bodyId(body.get("bloodRequestId")), message);
            }
            ApiInput.fields(body, "type", "receiverId", "bloodRequestId", "message");
            Object request = body.get("bloodRequestId");
            return new InteractionWrite(type, ApiInput.bodyId(body.get("receiverId")),
                    request == null ? null : ApiInput.bodyId(request), message);
        }
    }

    public record InteractionStatusPatch(InteractionStatus status) {
        public InteractionStatusPatch {
            if (status == null || status == InteractionStatus.PENDING) throw ApiInput.invalid();
        }

        public static InteractionStatusPatch parse(Map<String, ?> body) {
            ApiInput.fields(body, "status");
            return new InteractionStatusPatch(ApiInput.enumValue(body.get("status"), InteractionStatus.class));
        }
    }

    public record InteractionQuery(PageQuery page, boolean received) {
        public static InteractionQuery parse(MultiValueMap<String, String> query) {
            var page = PageQuery.parse(query, Set.of("direction"));
            String direction = ApiInput.text(query.getFirst("direction"), 8, true);
            return switch (direction) {
                case "received" -> new InteractionQuery(page, true);
                case "sent" -> new InteractionQuery(page, false);
                default -> throw ApiInput.invalid();
            };
        }
    }

    public record InteractionView(long id, long senderId, String senderDisplayName, long receiverId,
                                  String receiverDisplayName, Long bloodRequestId, InteractionType type,
                                  InteractionStatus status, String message, Instant createdAt, Instant updatedAt) {
        public static InteractionView from(Interaction interaction) {
            return from(interaction, interaction.getSender(), interaction.getReceiver(),
                    interaction.getStatus(), interaction.getUpdatedAt());
        }

        public static InteractionView from(Interaction interaction, User sender, User receiver,
                                           InteractionStatus status, Instant updatedAt) {
            return new InteractionView(interaction.getId(), sender.getId(), sender.getDisplayName(),
                    receiver.getId(), receiver.getDisplayName(), interaction.getBloodRequestId(), interaction.getType(),
                    status, interaction.getMessage(), interaction.getCreatedAt(), updatedAt);
        }
    }

    public record ContactShareWrite(String phone, String contactEmail) {
        public static ContactShareWrite parse(Map<String, ?> body) {
            ApiInput.fields(body, "consent", "phone", "contactEmail");
            if (!ApiInput.requiredBoolean(body, "consent")) throw ApiInput.invalid();
            String phone = ApiInput.phone(body.get("phone"));
            String email = ApiInput.contactEmail(body.get("contactEmail"));
            if (phone == null && email == null) throw ApiInput.invalid();
            return new ContactShareWrite(phone, email);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ContactShareView(long fromUserId, String phone, String contactEmail) {
        public static ContactShareView from(InteractionContactShare share) {
            return new ContactShareView(share.getKey().userId(), share.getPhone(), share.getContactEmail());
        }
    }
}
