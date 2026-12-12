package com.blood.bloodlink.dto;

import static org.junit.jupiter.api.Assertions.*;

import com.blood.bloodlink.dto.InteractionDto.*;
import com.blood.bloodlink.enums.InteractionStatus;
import com.blood.bloodlink.exception.ApiException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.util.LinkedMultiValueMap;

class InteractionDtoTest {
    @Test
    void validatesFieldsIdsAndMessageForEachInteractionType() {
        var solicitation = new HashMap<String, Object>(Map.of("type", "SOLICITATION", "receiverId", 1, "message", "  test  "));
        solicitation.put("bloodRequestId", null);
        assertNull(InteractionWrite.parse(solicitation).bloodRequestId());
        assertEquals("test", InteractionWrite.parse(solicitation).message());
        solicitation.put("message", "x".repeat(501));
        assertThrows(ApiException.class, () -> InteractionWrite.parse(solicitation));
        assertEquals(2L, InteractionWrite.parse(Map.of("type", "OFFER", "bloodRequestId", 2)).bloodRequestId());
        for (var invalid : List.of(
                Map.of("type", "OFFER", "bloodRequestId", 2, "receiverId", 1),
                Map.of("type", "OFFER", "bloodRequestId", "2"),
                Map.of("type", "SOLICITATION", "receiverId", 9_007_199_254_740_992L),
                Map.of("type", "SOLICITATION", "receiverId", 1, "senderId", 2),
                Map.of("type", "OFFER"))) {
            assertThrows(ApiException.class, () -> InteractionWrite.parse(invalid));
        }
    }

    @Test
    void requiresDirectionAndAcceptsOnlyFinalStatuses() {
        var query = new LinkedMultiValueMap<String, String>();
        assertThrows(ApiException.class, () -> InteractionQuery.parse(query));
        query.add("direction", "received");
        query.add("size", "3");
        assertTrue(InteractionQuery.parse(query).received());
        assertEquals(3, InteractionQuery.parse(query).page().size());
        query.add("direction", "sent");
        assertThrows(ApiException.class, () -> InteractionQuery.parse(query));
        assertEquals(InteractionStatus.ACCEPTED, InteractionStatusPatch.parse(Map.of("status", "ACCEPTED")).status());
        assertThrows(ApiException.class, () -> InteractionStatusPatch.parse(Map.of("status", "PENDING")));
    }

    @Test
    void requiresExplicitConsentAndAnExplicitValidContact() {
        assertEquals("fixture@example.test",
                ContactShareWrite.parse(Map.of("consent", true, "contactEmail", " fixture@example.test ")).contactEmail());
        for (var invalid : List.of(
                Map.of("consent", true, "phone", " "),
                Map.of("consent", false, "phone", "1234567"),
                Map.of("consent", "true", "phone", "1234567"),
                Map.of("consent", true, "contactEmail", "not-an-email"),
                Map.of("consent", true, "phone", "1234567", "userId", 1))) {
            assertThrows(ApiException.class, () -> ContactShareWrite.parse(invalid));
        }
    }
}
