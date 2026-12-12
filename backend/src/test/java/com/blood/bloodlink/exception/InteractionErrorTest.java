package com.blood.bloodlink.exception;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class InteractionErrorTest {
    @Test
    void sanitizesUnexpectedAndUnavailableErrors() throws Exception {
        var handler = new GlobalExceptionHandler();
        var request = new MockHttpServletRequest("PUT", "/api/interactions/9/contact-share");
        var internal = handler.unexpected(new IllegalStateException("private fixture detail"), request);
        assertEquals(500, internal.getStatusCode().value());
        assertEquals("INTERNAL_ERROR", internal.getBody().code());
        assertFalse(internal.getBody().message().contains("fixture detail"));
        assertEquals("no-store", internal.getHeaders().getCacheControl());
        var unavailable = handler.unavailable();
        assertEquals(503, unavailable.getStatusCode().value());
        assertEquals("SERVICE_UNAVAILABLE", unavailable.getBody().code());
    }
}
