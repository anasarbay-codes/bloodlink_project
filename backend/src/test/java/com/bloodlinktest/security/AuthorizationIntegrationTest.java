package com.bloodlinktest.security;

import com.blood.bloodlink.security.LocalAccountGuard;

import com.blood.bloodlink.config.*;
import com.blood.bloodlink.controller.UserController;
import com.blood.bloodlink.entity.User;
import com.blood.bloodlink.enums.AccountStatus;
import com.blood.bloodlink.enums.Role;
import com.blood.bloodlink.exception.GlobalExceptionHandler;
import com.blood.bloodlink.repository.UserRepository;
import com.blood.bloodlink.service.UserService;
import java.util.Optional;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.*;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringJUnitConfig(AuthorizationIntegrationTest.WebConfig.class)
@WebAppConfiguration
@TestPropertySource(properties = {
    "CLERK_ISSUER_URI=https://clerk.example.test",
    "CLERK_JWK_SET_URI=https://clerk.example.test/.well-known/jwks.json",
    "CLERK_AUTHORIZED_PARTIES=http://localhost:5173",
    "APP_CORS_ALLOWED_ORIGINS=http://localhost:5173"
})
class AuthorizationIntegrationTest {
    @Configuration
    @EnableWebSecurity
    @EnableWebMvc
    @Import({SecurityConfig.class, CorsConfig.class, LocalAccountGuard.class, AdminProbe.class,
            UserController.class, GlobalExceptionHandler.class})
    static class WebConfig {
        @Bean UserRepository users() { return mock(UserRepository.class); }
        @Bean UserService service() { return mock(UserService.class); }
    }

    @RestController
    static class AdminProbe {
        private final LocalAccountGuard guard;
        AdminProbe(LocalAccountGuard guard) { this.guard = guard; }

        @GetMapping("/api/admin/probe") String probe() { return "admin"; }

        @GetMapping("/api/private/probe/{owner}")
        String ownResource(@AuthenticationPrincipal Jwt jwt, @PathVariable long owner) {
            guard.requireOwner(guard.requireRole(jwt, Role.USER), owner);
            return "private";
        }
    }

    @Autowired WebApplicationContext context;
    @Autowired UserRepository users;
    @Autowired UserService service;
    MockMvc mvc;

    @BeforeEach
    void setup() {
        reset(users, service);
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void rejectsMissingAuthenticationAndUnonboardedAccounts() throws Exception {
        mvc.perform(get("/api/admin/probe")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
        mvc.perform(get("/api/admin/probe").with(jwt().jwt(token -> token.claim("email_verified", true))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ONBOARDING_REQUIRED"));
    }

    @Test
    void rejectsLocalUserEvenWithAdminClaimAndChecksSuspensionAgain() throws Exception {
        User local = mock(User.class);
        when(local.getRole()).thenReturn(Role.USER, Role.ADMIN);
        when(local.getAccountStatus()).thenReturn(AccountStatus.ACTIVE, AccountStatus.ACTIVE, AccountStatus.SUSPENDED);
        when(users.findByClerkId("alice")).thenReturn(Optional.of(local));
        var session = jwt().jwt(token -> token.subject("alice").claim("email_verified", true).claim("role", "ADMIN"));
        mvc.perform(get("/api/admin/probe").with(session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/probe").with(session)).andExpect(status().isOk());
        mvc.perform(get("/api/admin/probe").with(session)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_SUSPENDED"));
    }

    @Test
    void rejectsUnexpectedOnboardingFieldsAndQuery() throws Exception {
        var session = jwt().jwt(token -> token.claim("email_verified", true));
        mvc.perform(post("/api/users/onboarding").with(session).contentType("application/json")
                .content("{\"activeMode\":\"DONOR\",\"role\":\"ADMIN\"}")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/users/me").with(session).queryParam("clerkId", "someone"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void refusesAnotherAccountsResourceAndChecksVerifiedEmail() throws Exception {
        User local = mock(User.class);
        when(local.getRole()).thenReturn(Role.USER);
        when(local.getId()).thenReturn(1L);
        when(local.getAccountStatus()).thenReturn(AccountStatus.ACTIVE);
        when(users.findByClerkId("alice")).thenReturn(Optional.of(local));
        var session = jwt().jwt(token -> token.subject("alice").claim("email_verified", true));
        mvc.perform(get("/api/private/probe/1").with(session)).andExpect(status().isOk());
        mvc.perform(get("/api/private/probe/2").with(session)).andExpect(status().isForbidden());
        mvc.perform(get("/api/private/probe/1").with(jwt().jwt(token -> token.subject("alice")
                .claim("email_verified", "true")))).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));
    }

    @Test
    void failsClosedWith503WhenMysqlIsUnavailable() throws Exception {
        var session = jwt().jwt(token -> token.subject("alice").claim("email_verified", true));
        when(service.me(any(Jwt.class))).thenThrow(new DataAccessResourceFailureException("internal database detail"));
        when(service.onboard(any(Jwt.class), any())).thenThrow(new CannotCreateTransactionException("internal detail"));
        when(users.findByClerkId("alice")).thenThrow(new DataAccessResourceFailureException("internal database detail"));
        mvc.perform(get("/api/users/me").with(session)).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"))
                .andExpect(jsonPath("$.message").value("Service temporairement indisponible."));
        mvc.perform(post("/api/users/onboarding").with(session).contentType("application/json")
                .content("{\"activeMode\":\"DONOR\"}")).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"));
        mvc.perform(get("/api/private/probe/1").with(session)).andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.code").value("SERVICE_UNAVAILABLE"));
    }

    @Test
    void rejectsAdminOnUserRouteAndSuspendedUserOnTheSameRoute() throws Exception {
        User account = mock(User.class);
        when(account.getRole()).thenReturn(Role.ADMIN);
        when(account.getAccountStatus()).thenReturn(AccountStatus.ACTIVE, AccountStatus.SUSPENDED);
        when(users.findByClerkId("alice")).thenReturn(Optional.of(account));
        var session = jwt().jwt(token -> token.subject("alice").claim("email_verified", true));
        mvc.perform(get("/api/private/probe/1").with(session)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
        when(account.getRole()).thenReturn(Role.USER);
        mvc.perform(get("/api/private/probe/1").with(session)).andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_SUSPENDED"));
    }

    @Test
    void allowsPreflightForConfiguredOriginOnly() throws Exception {
        mvc.perform(options("/api/users/me").header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "GET")
                .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
        mvc.perform(options("/api/users/me").header("Origin", "https://other.example.test")
                .header("Access-Control-Request-Method", "GET")).andExpect(status().isForbidden());
    }

    @Test
    void allowsDonorProfilePutPreflightWithoutBypassingAuthentication() throws Exception {
        String origin = "http://localhost:5173";
        mvc.perform(options("/api/donors/me").header("Origin", origin)
                        .header("Access-Control-Request-Method", "PUT")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", origin))
                .andExpect(header().string("Access-Control-Allow-Methods", containsString("PUT")));
        mvc.perform(options("/api/donors/me").header("Origin", "https://other.example.test")
                        .header("Access-Control-Request-Method", "PUT"))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/donors/me").header("Origin", origin).contentType("application/json").content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
