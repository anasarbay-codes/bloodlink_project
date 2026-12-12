package com.blood.bloodlink.dto;

import com.blood.bloodlink.entity.BloodRequest;
import com.blood.bloodlink.enums.BloodType;
import com.blood.bloodlink.enums.RequestStatus;
import com.blood.bloodlink.enums.UrgencyLevel;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;
import java.util.Set;
import org.springframework.util.MultiValueMap;

public final class BloodRequestDto {
    private BloodRequestDto() {}

    public record RequestWrite(String title, BloodType bloodType, String city, UrgencyLevel urgencyLevel,
                               String description, String collectionCenter, String phone, String contactEmail,
                               boolean shareContact) {
        public static RequestWrite parse(Map<String, ?> body) {
            ApiInput.fields(body, "title", "bloodType", "city", "urgencyLevel", "description", "collectionCenter",
                    "phone", "contactEmail", "shareContact");
            String phone = ApiInput.phone(body.get("phone"));
            String email = ApiInput.contactEmail(body.get("contactEmail"));
            return new RequestWrite(ApiInput.text(body.get("title"), 120, true),
                    ApiInput.enumValue(body.get("bloodType"), BloodType.class), ApiInput.text(body.get("city"), 100, true),
                    ApiInput.enumValue(body.get("urgencyLevel"), UrgencyLevel.class),
                    ApiInput.text(body.get("description"), 2000, false), ApiInput.text(body.get("collectionCenter"), 150, false),
                    phone, email, ApiInput.shareContact(body, phone, email));
        }
    }

    public record RequestStatusPatch(RequestStatus status) {
        public RequestStatusPatch {
            if (status != RequestStatus.CLOSED && status != RequestStatus.CANCELLED) throw ApiInput.invalid();
        }

        public static RequestStatusPatch parse(Map<String, ?> body) {
            ApiInput.fields(body, "status");
            return new RequestStatusPatch(ApiInput.enumValue(body.get("status"), RequestStatus.class));
        }
    }

    public record Search(PageQuery page, BloodType bloodType, String city, UrgencyLevel urgencyLevel) {
        public static Search parse(MultiValueMap<String, String> query) {
            var page = PageQuery.parse(query, Set.of("bloodType", "city", "urgencyLevel"));
            String blood = query.getFirst("bloodType");
            String urgency = query.getFirst("urgencyLevel");
            return new Search(page, blood == null ? null : ApiInput.enumValue(blood, BloodType.class),
                    query.containsKey("city") ? ApiInput.text(query.getFirst("city"), 100, true) : null,
                    urgency == null ? null : ApiInput.enumValue(urgency, UrgencyLevel.class));
        }
    }

    public sealed interface Detail permits RequestOwn, RequestView {}

    public record RequestOwn(long id, long requesterId, String title, BloodType bloodType, String city,
                             UrgencyLevel urgencyLevel, String description, String collectionCenter, String phone,
                             String contactEmail, boolean shareContact, RequestStatus status, boolean moderatedHidden,
                             Instant createdAt, Instant updatedAt) implements Detail {
        public static RequestOwn from(BloodRequest request) {
            return new RequestOwn(request.getId(), request.getRequester().getId(), request.getTitle(),
                    request.getBloodType(), request.getCity(), request.getUrgencyLevel(), request.getDescription(),
                    request.getCollectionCenter(), request.getPhone(), request.getContactEmail(), request.isShareContact(),
                    request.getStatus(), request.isModeratedHidden(), request.getCreatedAt(), request.getUpdatedAt());
        }
    }

    public record RequestView(long id, long requesterId, String requesterDisplayName, String title, BloodType bloodType,
                              String city, UrgencyLevel urgencyLevel, String description, String collectionCenter,
                              RequestStatus status, Instant createdAt, Instant updatedAt,
                              @JsonInclude(JsonInclude.Include.NON_NULL) String phone,
                              @JsonInclude(JsonInclude.Include.NON_NULL) String contactEmail) implements Detail {
        public static RequestView from(BloodRequest request) {
            return new RequestView(request.getId(), request.getRequester().getId(), request.getRequester().getDisplayName(),
                    request.getTitle(), request.getBloodType(), request.getCity(), request.getUrgencyLevel(),
                    request.getDescription(), request.getCollectionCenter(), request.getStatus(), request.getCreatedAt(),
                    request.getUpdatedAt(), request.isShareContact() ? request.getPhone() : null,
                    request.isShareContact() ? request.getContactEmail() : null);
        }
    }
}
