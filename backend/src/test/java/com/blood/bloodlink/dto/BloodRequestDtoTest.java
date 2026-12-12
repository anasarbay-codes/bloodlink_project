package com.blood.bloodlink.dto;

import static org.junit.jupiter.api.Assertions.*;

import com.blood.bloodlink.dto.BloodRequestDto.RequestStatusPatch;
import com.blood.bloodlink.dto.BloodRequestDto.RequestWrite;
import com.blood.bloodlink.enums.RequestStatus;
import com.blood.bloodlink.exception.ApiException;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class BloodRequestDtoTest {
    @Test
    void trimsFieldsAndCountsUnicodeCharacters() {
        var values = validBody();
        values.put("title", " " + "🩸".repeat(120) + " ");
        values.put("collectionCenter", " ");
        values.put("description", null);
        values.put("phone", " +212 600 000 000 ");
        values.put("shareContact", true);

        var request = RequestWrite.parse(values);
        assertEquals("🩸".repeat(120), request.title());
        assertNull(request.collectionCenter());
        assertNull(request.description());
        assertEquals("+212 600 000 000", request.phone());
        assertTrue(request.shareContact());
        values.put("title", "🩸".repeat(121));
        assertInvalid(values);
    }

    @Test
    void rejectsInvalidRequiredFieldsAndOptionalSizes() {
        var values = validBody();
        for (var invalid : Map.of("bloodType", "o_pos", "city", " ", "urgencyLevel", 1,
                "description", "x".repeat(2001), "collectionCenter", "x".repeat(151)).entrySet()) {
            values.put(invalid.getKey(), invalid.getValue());
            assertInvalid(values);
            values = validBody();
        }
        values.remove("title");
        assertInvalid(values);
    }

    @Test
    void requiresValidContactsAndExplicitBooleanConsent() {
        var values = validBody();
        assertFalse(RequestWrite.parse(values).shareContact());
        values.put("shareContact", null);
        assertInvalid(values);
        values.put("shareContact", "true");
        assertInvalid(values);
        values.put("shareContact", true);
        assertInvalid(values);
        values.put("contactEmail", "Test <test@example.test>");
        assertInvalid(values);
        values.put("contactEmail", "test@example.test");
        values.put("phone", "123456");
        assertInvalid(values);
        values.remove("phone");
        assertEquals("test@example.test", RequestWrite.parse(values).contactEmail());
    }

    @Test
    void statusPatchAcceptsOnlyFinalStatusesAndNoOtherFields() {
        assertEquals(RequestStatus.CLOSED, RequestStatusPatch.parse(Map.of("status", "CLOSED")).status());
        assertEquals(RequestStatus.CANCELLED, RequestStatusPatch.parse(Map.of("status", "CANCELLED")).status());
        assertThrows(ApiException.class, () -> RequestStatusPatch.parse(Map.of("status", "OPEN")));
        assertThrows(ApiException.class, () -> RequestStatusPatch.parse(Map.of()));
        assertThrows(ApiException.class, () -> RequestStatusPatch.parse(Map.of("status", "CLOSED", "id", 2)));
    }

    private static Map<String, Object> validBody() {
        return new HashMap<>(Map.of("title", "Donneurs", "bloodType", "O_POS", "city", "Fès", "urgencyLevel", "URGENT"));
    }

    private static void assertInvalid(Map<String, Object> values) {
        assertEquals("VALIDATION_ERROR", assertThrows(ApiException.class, () -> RequestWrite.parse(values)).code());
    }
}
