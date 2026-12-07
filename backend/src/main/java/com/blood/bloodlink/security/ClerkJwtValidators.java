package com.blood.bloodlink.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jwt.*;

public final class ClerkJwtValidators {
    private static final Logger DIAGNOSTIC = LoggerFactory.getLogger("bloodlink.auth.diagnostic");
    private static final Duration CLOCK_SKEW = Duration.ofSeconds(60);

    private ClerkJwtValidators() {}

    public static OAuth2TokenValidator<Jwt> forApi(String issuer, String audience, Set<String> origins) {
        var timestamp = new JwtTimestampValidator(CLOCK_SKEW);
        var issuerCheck = new JwtIssuerValidator(issuer);
        return new DelegatingOAuth2TokenValidator<>(
                jwt -> {
                    if (jwt.getExpiresAt() == null) return rejected("EXP_MISSING");
                    if (jwt.getNotBefore() == null) return rejected("NBF_MISSING");
                    var result = timestamp.validate(jwt);
                    if (result.hasErrors()) {
                        String reason = jwt.getNotBefore().isAfter(Instant.now().plus(CLOCK_SKEW))
                                ? "NBF_IN_FUTURE" : "TIMESTAMP_INVALID";
                        DIAGNOSTIC.debug("Clerk JWT rejected: {}", reason);
                    }
                    return result;
                },
                jwt -> {
                    var result = issuerCheck.validate(jwt);
                    if (result.hasErrors()) DIAGNOSTIC.debug("Clerk JWT rejected: ISS_MISMATCH");
                    return result;
                },
                jwt -> {
                    Object party = jwt.getClaims().get("azp");
                    if (!meaningful(jwt.getSubject()) || jwt.getSubject().length() > 191) return rejected("SUB_INVALID");
                    if (!(jwt.getClaims().get("sid") instanceof String session) || !meaningful(session)) {
                        return rejected("SID_INVALID");
                    }
                    if (jwt.getAudience() == null || !jwt.getAudience().contains(audience)) return rejected("AUD_MISMATCH");
                    if (!(party instanceof String origin)) return rejected("AZP_MISSING_OR_INVALID");
                    if (!origins.contains(origin)) return rejected("AZP_MISMATCH");
                    if ("pending".equals(jwt.getClaims().get("sts"))) return rejected("SESSION_PENDING");
                    return OAuth2TokenValidatorResult.success();
                });
    }

    private static OAuth2TokenValidatorResult rejected(String category) {
        DIAGNOSTIC.debug("Clerk JWT rejected: {}", category);
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Invalid session claims", null));
    }

    private static boolean meaningful(String value) {
        return value != null && !value.isBlank();
    }
}
