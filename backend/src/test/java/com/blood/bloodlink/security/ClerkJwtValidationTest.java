package com.blood.bloodlink.security;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.*;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import java.security.*;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.Set;
import java.util.function.Consumer;
import org.junit.jupiter.api.*;
import org.springframework.security.oauth2.jwt.*;
import static org.junit.jupiter.api.Assertions.*;

class ClerkJwtValidationTest {
    private static final String ISSUER = "https://clerk.example.test";
    private static final String ORIGIN = "http://localhost:5173";
    private static final String AUDIENCE = "bloodlink-api";
    private static KeyPair key;
    private static KeyPair otherKey;
    private static NimbusJwtDecoder decoder;

    @BeforeAll
    static void setup() throws Exception {
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        key = generator.generateKeyPair();
        otherKey = generator.generateKeyPair();
        decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) key.getPublic()).build();
        decoder.setJwtValidator(ClerkJwtValidators.forApi(ISSUER, AUDIENCE, Set.of(ORIGIN)));
    }

    @Test
    void acceptsSignedSession() throws Exception {
        assertEquals("user_fixture", decoder.decode(token(key, claims -> {})).getSubject());
    }

    @Test
    void rejectsUntrustedSignature() throws Exception {
        assertInvalid(token(otherKey, claims -> {}));
    }

    @Test
    void rejectsAnOtherwiseValidClerkSessionWhenTheVerifierIsAnHourBehind() throws Exception {
        Instant clerkNow = Instant.now().plusSeconds(3600);
        String signed = token(key, claims -> claims.issueTime(Date.from(clerkNow))
                .notBeforeTime(Date.from(clerkNow.minusSeconds(5)))
                .expirationTime(Date.from(clerkNow.plusSeconds(60))));
        assertThrows(JwtValidationException.class, () -> decoder.decode(signed));
        assertEquals("user_fixture", decoder.decode(token(key, claims -> {})).getSubject());
    }

    @Test
    void rejectsInvalidOrMissingSessionClaims() throws Exception {
        assertInvalid(token(key, claims -> claims.issuer("https://wrong.example.test")));
        assertInvalid(token(key, claims -> claims.audience("wrong")));
        assertInvalid(token(key, claims -> claims.claim("azp", "https://wrong.example.test")));
        assertInvalid(token(key, claims -> claims.claim("azp", null)));
        assertInvalid(token(key, claims -> claims.claim("sid", "")));
        assertInvalid(token(key, claims -> claims.claim("sts", "pending")));
        assertInvalid(token(key, claims -> claims.subject(" ")));
        assertInvalid(token(key, claims -> claims.expirationTime(null)));
        assertInvalid(token(key, claims -> claims.notBeforeTime(null)));
        assertInvalid(token(key, claims -> claims.expirationTime(Date.from(Instant.now().minusSeconds(120)))));
        assertInvalid(token(key, claims -> claims.notBeforeTime(Date.from(Instant.now().plusSeconds(120)))));
    }

    @Test
    void refreshesPublicJwksOnKeyRotation() throws Exception {
        String jwks = ISSUER + "/.well-known/jwks.json";
        RestTemplate transport = new RestTemplate();
        MockRestServiceServer upstream = MockRestServiceServer.bindTo(transport).build();
        upstream.expect(requestTo(jwks)).andRespond(withSuccess(jwks(key, "old"), MediaType.APPLICATION_JSON));
        upstream.expect(requestTo(jwks)).andRespond(withSuccess(jwks(otherKey, "new"), MediaType.APPLICATION_JSON));
        NimbusJwtDecoder remote = NimbusJwtDecoder.withJwkSetUri(jwks).restOperations(transport).build();
        remote.setJwtValidator(ClerkJwtValidators.forApi(ISSUER, AUDIENCE, Set.of(ORIGIN)));
        assertEquals("user_fixture", remote.decode(token(key, "old", JWSAlgorithm.RS256, claims -> {})).getSubject());
        assertEquals("user_fixture", remote.decode(token(otherKey, "new", JWSAlgorithm.RS256, claims -> {})).getSubject());
        assertThrows(JwtException.class,
                () -> remote.decode(token(otherKey, "new", JWSAlgorithm.RS512, claims -> {})));
        upstream.verify();
    }

    private String jwks(KeyPair pair, String kid) {
        return new JWKSet(new RSAKey.Builder((RSAPublicKey) pair.getPublic()).keyID(kid).build()).toString();
    }

    private void assertInvalid(String token) {
        assertThrows(JwtException.class, () -> decoder.decode(token));
    }

    private String token(KeyPair signingKey, Consumer<JWTClaimsSet.Builder> changes) throws Exception {
        return token(signingKey, "old", JWSAlgorithm.RS256, changes);
    }

    private String token(KeyPair signingKey, String kid, JWSAlgorithm algorithm,
                         Consumer<JWTClaimsSet.Builder> changes) throws Exception {
        Instant now = Instant.now();
        var claims = new JWTClaimsSet.Builder().issuer(ISSUER).subject("user_fixture").audience(AUDIENCE)
                .expirationTime(Date.from(now.plusSeconds(120))).notBeforeTime(Date.from(now.minusSeconds(5)))
                .claim("azp", ORIGIN).claim("sid", "sess_fixture").claim("email_verified", true);
        changes.accept(claims);
        var token = new SignedJWT(new JWSHeader.Builder(algorithm).keyID(kid).build(), claims.build());
        token.sign(new RSASSASigner(signingKey.getPrivate()));
        return token.serialize();
    }
}
