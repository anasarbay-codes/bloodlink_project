package com.blood.bloodlink;

import com.blood.bloodlink.dto.*;
import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.repository.UserRepository;
import com.blood.bloodlink.service.UserService;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.security.LocalAccountGuard;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.junit.jupiter.api.Assertions.*;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BloodlinkApplicationTests {
    private static ConfigurableApplicationContext context;

    @BeforeAll
    static void start() {
        Assumptions.assumeTrue(System.getenv("TEST_DB_PASSWORD") != null || Files.exists(Path.of(".env"))
                || Files.exists(Path.of("backend/.env")), "Configurer TEST_DB_PASSWORD dans backend/.env.");
        context = new SpringApplicationBuilder(BloodlinkApplication.class).profiles("test")
                .web(WebApplicationType.SERVLET)
                .run("--server.port=0", "--server.address=127.0.0.1", "--app.admin.bootstrap.enabled=false");
    }

    @AfterAll
    static void stop() {
        if (context != null) context.close();
    }

    @Test
    void concurrentOnboardingAndPersistentSwitch() throws Exception {
        var users = context.getBean(UserService.class);
        var repository = context.getBean(UserRepository.class);
        Jwt jwt = jwt(true);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            var first = executor.submit(() -> {
                start.await();
                return users.onboard(jwt, new OnboardingRequest(UserMode.DONOR, "Fixture"));
            });
            var second = executor.submit(() -> {
                start.await();
                return users.onboard(jwt, new OnboardingRequest(UserMode.REQUESTER, "Fixture"));
            });
            start.countDown();
            var a = first.get(20, TimeUnit.SECONDS);
            var b = second.get(20, TimeUnit.SECONDS);
            assertNotEquals(a.created(), b.created());
            assertEquals(a.user(), b.user());
            for (int i = 0; i < 10; i++) {
                assertEquals(a.user(), users.onboard(jwt, new OnboardingRequest(UserMode.REQUESTER, "Other")).user());
            }
            for (int i = 0; i < 10; i++) {
                assertEquals(UserMode.REQUESTER, users.changeMode(jwt, new ModeRequest(UserMode.REQUESTER)).activeMode());
                assertEquals(UserMode.DONOR, users.changeMode(jwt, new ModeRequest(UserMode.DONOR)).activeMode());
            }
            var persisted = users.me(jwt);
            assertEquals(persisted, users.changeMode(jwt, new ModeRequest(persisted.activeMode())));
            assertEquals(a.user().id(), persisted.id());
            assertEquals(a.user().createdAt(), persisted.createdAt());
            assertEquals(Role.USER, persisted.role());
        } finally {
            executor.shutdownNow();
            executor.awaitTermination(20, TimeUnit.SECONDS);
            repository.findByClerkId(jwt.getSubject()).ifPresent(repository::delete);
        }
    }

    @Test
    void preservesRolesModesAndIsolationWhenAnExistingAccountIsSuspended() {
        var users = context.getBean(UserService.class);
        var repository = context.getBean(UserRepository.class);
        var jdbc = context.getBean(JdbcTemplate.class);
        Jwt alice = jwt(true);
        Jwt bob = jwt(true);
        try {
            var user = users.onboard(alice, new OnboardingRequest(UserMode.DONOR, "Fixture A")).user();
            var admin = users.onboard(bob, new OnboardingRequest(UserMode.REQUESTER, "Fixture B")).user();
            assertNotEquals(user.id(), admin.id());
            assertEquals(1, jdbc.update("UPDATE users SET role = 'ADMIN' WHERE id = ?", admin.id()));
            var promoted = users.me(bob);
            assertEquals(Role.ADMIN, promoted.role());
            assertEquals(promoted, users.onboard(bob, new OnboardingRequest(UserMode.DONOR, "Ignored")).user());
            assertEquals("FORBIDDEN", assertThrows(ApiException.class,
                    () -> users.changeMode(bob, new ModeRequest(UserMode.DONOR))).code());
            for (Jwt subject : new Jwt[] {alice, bob}) {
                var account = users.me(subject);
                assertEquals(1, jdbc.update("UPDATE users SET account_status = 'SUSPENDED' WHERE id = ?", account.id()));
                assertEquals("ACCOUNT_SUSPENDED", assertThrows(ApiException.class, () -> users.me(subject)).code());
                assertEquals("ACCOUNT_SUSPENDED", assertThrows(ApiException.class,
                        () -> users.onboard(subject, new OnboardingRequest(UserMode.DONOR, "Ignored"))).code());
                assertEquals("ACCOUNT_SUSPENDED", assertThrows(ApiException.class,
                        () -> users.changeMode(subject, new ModeRequest(UserMode.DONOR))).code());
                var stored = repository.findByClerkId(subject.getSubject()).orElseThrow();
                assertEquals(account.role(), stored.getRole());
                assertEquals(account.activeMode(), stored.getActiveMode());
                assertEquals(AccountStatus.SUSPENDED, stored.getAccountStatus());
                if (subject == alice) assertEquals(promoted, users.me(bob));
            }
        } finally {
            repository.findByClerkId(alice.getSubject()).ifPresent(repository::delete);
            repository.findByClerkId(bob.getSubject()).ifPresent(repository::delete);
        }
    }

    @Test
    void concurrentModeChangesUpdateOnlyTheMode() throws Exception {
        var users = context.getBean(UserService.class);
        var repository = context.getBean(UserRepository.class);
        Jwt subject = jwt(true);
        var executor = Executors.newFixedThreadPool(2);
        try {
            var initial = users.onboard(subject, new OnboardingRequest(UserMode.DONOR, "Concurrent")).user();
            var barrier = new CyclicBarrier(2);
            var donor = executor.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return users.changeMode(subject, new ModeRequest(UserMode.DONOR));
            });
            var requester = executor.submit(() -> {
                barrier.await(10, TimeUnit.SECONDS);
                return users.changeMode(subject, new ModeRequest(UserMode.REQUESTER));
            });
            var donorResult = donor.get(20, TimeUnit.SECONDS);
            var requesterResult = requester.get(20, TimeUnit.SECONDS);
            assertEquals(UserMode.DONOR, donorResult.activeMode());
            assertEquals(UserMode.REQUESTER, requesterResult.activeMode());
            var stored = users.me(subject);
            assertTrue(stored.equals(donorResult) || stored.equals(requesterResult));
            assertEquals(initial, new UserResponse(stored.id(), stored.displayName(), stored.role(),
                    initial.activeMode(), stored.accountStatus(), stored.createdAt()));
            assertEquals("ONBOARDING_REQUIRED", assertThrows(ApiException.class,
                    () -> users.changeMode(jwt(true), new ModeRequest(UserMode.DONOR))).code());
        } finally {
            executor.shutdownNow();
            executor.awaitTermination(20, TimeUnit.SECONDS);
            repository.findByClerkId(subject.getSubject()).ifPresent(repository::delete);
        }
    }

    @Test
    void onboardingHttpContractUsesTheRealUserService() throws Exception {
        var repository = context.getBean(UserRepository.class);
        var mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).apply(springSecurity()).build();
        Jwt subject = jwt(true);
        var signedIn = SecurityMockMvcRequestPostProcessors.jwt().jwt(subject);
        try {
            mvc.perform(get("/api/users/me").with(signedIn)).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.code").value("PROFILE_NOT_FOUND"));
            for (String invalid : new String[] {"{}", "{\"activeMode\":\"ADMIN\"}",
                    "{\"activeMode\":\"DONOR\",\"role\":\"ADMIN\"}"}) {
                mvc.perform(post("/api/users/onboarding").with(signedIn).contentType("application/json").content(invalid))
                        .andExpect(status().isBadRequest());
            }
            assertTrue(repository.findByClerkId(subject.getSubject()).isEmpty());
            mvc.perform(post("/api/users/onboarding").with(signedIn).contentType("application/json")
                    .content("{\"activeMode\":\"DONOR\",\"displayName\":\"Fixture\"}"))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("USER"));
            long id = repository.findByClerkId(subject.getSubject()).orElseThrow().getId();
            mvc.perform(post("/api/users/onboarding").with(signedIn).contentType("application/json")
                    .content("{\"activeMode\":\"REQUESTER\"}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.activeMode").value("DONOR"))
                    .andExpect(jsonPath("$.id").value((int) id));
            mvc.perform(patch("/api/users/me/mode").with(signedIn).contentType("application/json")
                    .content("{\"activeMode\":\"ADMIN\"}")).andExpect(status().isBadRequest());
            assertEquals(UserMode.DONOR, repository.findByClerkId(subject.getSubject()).orElseThrow().getActiveMode());
        } finally {
            repository.findByClerkId(subject.getSubject()).ifPresent(repository::delete);
        }
    }

    @Test
    void rejectsAccessBeforeOnboardingAndBeforeEmailVerification() {
        var users = context.getBean(UserService.class);
        var guard = context.getBean(LocalAccountGuard.class);
        assertEquals("PROFILE_NOT_FOUND", assertThrows(ApiException.class, () -> users.me(jwt(true))).code());
        assertEquals("ONBOARDING_REQUIRED", assertThrows(ApiException.class,
                () -> guard.requireRole(jwt(true), Role.USER)).code());
        assertEquals("EMAIL_NOT_VERIFIED", assertThrows(ApiException.class, () -> users.me(jwt(false))).code());
    }

    private static Jwt jwt(boolean verified) {
        return Jwt.withTokenValue("fixture").header("alg", "RS256")
                .subject("fixture_" + UUID.randomUUID()).claim("email_verified", verified).build();
    }
}
