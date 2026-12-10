package com.blood.bloodlink.dto;

import com.blood.bloodlink.entity.DonorProfile;
import com.blood.bloodlink.enums.BloodType;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.regex.Pattern;

public final class DonorDto {
    private static final Pattern PHONE = Pattern.compile("\\+?[0-9 .()\\-]+");
    private static final Pattern EMAIL = Pattern.compile("[^\\s@<>,;]+@[^\\s@<>,;]+\\.[^\\s@<>,;]+");

    private DonorDto() {}

    public record Write(BloodType bloodType, String city, String phone, String contactEmail,
                        LocalDate lastDonationDate, boolean shareContact, Boolean available) {
        public static Write parse(Map<String, ?> body) {
            ApiInput.fields(body, "bloodType", "city", "phone", "contactEmail", "lastDonationDate",
                    "shareContact", "available");
            String phone = ApiInput.text(body.get("phone"), 30, false);
            if (phone != null && (!PHONE.matcher(phone).matches()
                    || phone.chars().filter(c -> c >= '0' && c <= '9').count() < 7
                    || phone.chars().filter(c -> c >= '0' && c <= '9').count() > 15)) throw ApiInput.invalid();
            String email = ApiInput.text(body.get("contactEmail"), 254, false);
            if (email != null && !EMAIL.matcher(email).matches()) throw ApiInput.invalid();
            boolean share = Boolean.TRUE.equals(ApiInput.optionalBoolean(body, "shareContact"));
            if (share && phone == null && email == null) throw ApiInput.invalid();
            return new Write(ApiInput.enumValue(body.get("bloodType"), BloodType.class),
                    ApiInput.text(body.get("city"), 100, true), phone, email, parseDate(body.get("lastDonationDate")),
                    share, ApiInput.optionalBoolean(body, "available"));
        }
    }

    public record Own(long userId, BloodType bloodType, String city, boolean available, boolean published,
                      boolean moderatedHidden, boolean shareContact, String phone, String contactEmail,
                      LocalDate lastDonationDate, Instant createdAt, Instant updatedAt) {
        public static Own from(DonorProfile profile) {
            return new Own(profile.getUserId(), profile.getBloodType(), profile.getCity(), profile.isAvailable(),
                    profile.isPublished(), profile.isModeratedHidden(), profile.isShareContact(), profile.getPhone(),
                    profile.getContactEmail(), profile.getLastDonationDate(), profile.getCreatedAt(), profile.getUpdatedAt());
        }
    }

    public record View(long userId, String displayName, BloodType bloodType, String city, boolean available,
                       LocalDate lastDonationDate, Instant createdAt, Instant updatedAt,
                       @JsonInclude(JsonInclude.Include.NON_NULL) String phone,
                       @JsonInclude(JsonInclude.Include.NON_NULL) String contactEmail) {
        public static View from(DonorProfile profile) {
            return new View(profile.getUserId(), profile.getUser().getDisplayName(), profile.getBloodType(),
                    profile.getCity(), profile.isAvailable(), profile.getLastDonationDate(), profile.getCreatedAt(),
                    profile.getUpdatedAt(), profile.isShareContact() ? profile.getPhone() : null,
                    profile.isShareContact() ? profile.getContactEmail() : null);
        }
    }

    private static LocalDate parseDate(Object value) {
        String text = ApiInput.text(value, 10, false);
        if (text == null) return null;
        if (!text.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) throw ApiInput.invalid();
        try {
            LocalDate date = LocalDate.parse(text);
            if (date.getYear() < 1000 || date.isAfter(LocalDate.now(ZoneOffset.UTC))) throw ApiInput.invalid();
            return date;
        } catch (DateTimeParseException ex) {
            throw ApiInput.invalid();
        }
    }
}
