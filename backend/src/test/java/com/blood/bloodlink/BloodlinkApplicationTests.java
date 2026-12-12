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
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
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

    @Test
    void persistsDonorProfileAndRechecksVisibilityAndConsent() throws Exception {
        var users = context.getBean(UserService.class);
        var repository = context.getBean(UserRepository.class);
        var jdbc = context.getBean(JdbcTemplate.class);
        var mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).apply(springSecurity()).build();
        Jwt owner = jwt(true);
        Jwt other = jwt(true);
        var ownerSession = SecurityMockMvcRequestPostProcessors.jwt().jwt(owner);
        var otherSession = SecurityMockMvcRequestPostProcessors.jwt().jwt(other);
        long id = users.onboard(owner, new OnboardingRequest(UserMode.DONOR, "Donneur test")).user().id();
        users.onboard(other, new OnboardingRequest(UserMode.REQUESTER, "Demandeur test"));
        String profile = "/api/donors/" + id;
        try {
            mvc.perform(get("/api/donors/me").with(ownerSession)).andExpect(status().isNotFound());
            mvc.perform(put("/api/donors/me").with(ownerSession).contentType("application/json")
                    .content("""
                            {"bloodType":"O_POS","city":"Fès","available":true,"contactEmail":"donor@example.test"}
                            """)).andExpect(status().isCreated()).andExpect(jsonPath("$.published").value(true))
                    .andExpect(jsonPath("$.contactEmail").value("donor@example.test"));
            mvc.perform(get(profile).with(otherSession)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.contactEmail").doesNotHaveJsonPath()).andExpect(jsonPath("$.phone").doesNotHaveJsonPath());
            mvc.perform(get("/api/donors").param("city", "fÈs").param("bloodType", "O_POS").with(otherSession))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].userId").value((int) id));
            mvc.perform(get("/api/donors").param("city", "fes").with(otherSession))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.items.length()").value(0));
            mvc.perform(put("/api/donors/me").with(ownerSession).contentType("application/json")
                    .content("""
                            {"bloodType":"O_POS","city":"Fès","contactEmail":"donor@example.test","shareContact":true}
                            """)).andExpect(status().isOk()).andExpect(jsonPath("$.available").value(true));
            mvc.perform(get(profile).with(otherSession)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.contactEmail").value("donor@example.test"));
            mvc.perform(patch("/api/donors/me/visibility").with(ownerSession).contentType("application/json")
                    .content("{\"published\":false}")).andExpect(status().isOk());
            mvc.perform(get(profile).with(otherSession)).andExpect(status().isNotFound());
            mvc.perform(get("/api/donors/me").with(ownerSession)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.published").value(false));
        } finally {
            jdbc.update("delete from donor_profiles where user_id = ?", id);
            repository.findByClerkId(owner.getSubject()).ifPresent(repository::delete);
            repository.findByClerkId(other.getSubject()).ifPresent(repository::delete);
        }
    }

    @Test
    void reportsAndModerationRespectRolesAndPersistTheDecision() throws Exception {
        Assumptions.assumeFalse(context.getEnvironment().matchesProfiles("donor-only"));
        var users = context.getBean(UserService.class);
        var repository = context.getBean(UserRepository.class);
        var jdbc = context.getBean(JdbcTemplate.class);
        var mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).apply(springSecurity()).build();
        Jwt owner = jwt(true);
        Jwt other = jwt(true);
        Jwt moderator = jwt(true);
        var ownerSession = SecurityMockMvcRequestPostProcessors.jwt().jwt(owner);
        var otherSession = SecurityMockMvcRequestPostProcessors.jwt().jwt(other);
        var moderatorSession = SecurityMockMvcRequestPostProcessors.jwt().jwt(moderator);
        long id = users.onboard(owner, new OnboardingRequest(UserMode.DONOR, "Cible test")).user().id();
        long reporter = users.onboard(other, new OnboardingRequest(UserMode.REQUESTER, "Rapporteur test")).user().id();
        long admin = users.onboard(moderator, new OnboardingRequest(UserMode.DONOR, "Admin test")).user().id();
        jdbc.update("update users set role = 'ADMIN' where id = ?", admin);
        try {
            mvc.perform(put("/api/donors/me").with(ownerSession).contentType("application/json")
                    .content("{\"bloodType\":\"A_POS\",\"city\":\"Rabat\",\"available\":true}"))
                    .andExpect(status().isCreated());
            mvc.perform(post("/api/reports").with(otherSession).contentType("application/json")
                    .content("{\"targetType\":\"DONOR_PROFILE\",\"targetId\":" + id + ",\"reason\":\"Test\"}"))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"));
            long reportId = jdbc.queryForObject("select id from reports where reporter_id = ?", Long.class, reporter);
            String report = "/api/admin/reports/" + reportId;
            mvc.perform(get("/api/admin/reports").with(otherSession)).andExpect(status().isForbidden());
            mvc.perform(get("/api/admin/reports").with(moderatorSession).param("status", "PENDING"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.items[0].id").value((int) reportId));
            mvc.perform(patch("/api/admin/donors/" + id + "/visibility").with(moderatorSession)
                    .contentType("application/json").content("{\"moderatedHidden\":true}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.moderatedHidden").value(true));
            mvc.perform(get(report + "/target").with(moderatorSession)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.moderatedHidden").value(true)).andExpect(jsonPath("$.phone").doesNotHaveJsonPath());
            mvc.perform(get("/api/donors/" + id).with(otherSession)).andExpect(status().isNotFound());
            mvc.perform(patch(report + "/status").with(moderatorSession).contentType("application/json")
                    .content("{\"status\":\"RESOLVED\"}")).andExpect(status().isOk());
            mvc.perform(patch(report + "/status").with(moderatorSession).contentType("application/json")
                    .content("{\"status\":\"DISMISSED\"}")).andExpect(status().isConflict());
        } finally {
            jdbc.update("delete from reports where reporter_id = ?", reporter);
            jdbc.update("delete from donor_profiles where user_id = ?", id);
            for (Jwt subject : new Jwt[] {owner, other, moderator}) {
                repository.findByClerkId(subject.getSubject()).ifPresent(repository::delete);
            }
        }
    }

    @Test
    void deduplicatesPendingInteractionsWithAndWithoutARequest() {
        var jdbc = context.getBean(JdbcTemplate.class);
        var transaction = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        transaction.executeWithoutResult(status -> {
            status.setRollbackOnly();
            String userInsert = "insert into users (clerk_id, display_name, active_mode) values (?, ?, ?)";
            jdbc.update(userInsert, UUID.randomUUID().toString(), "Expéditeur test", "REQUESTER");
            Long senderId = jdbc.queryForObject("select last_insert_id()", Long.class);
            jdbc.update(userInsert, UUID.randomUUID().toString(), "Destinataire test", "DONOR");
            Long receiverId = jdbc.queryForObject("select last_insert_id()", Long.class);
            jdbc.update("""
                    insert into blood_requests (requester_id, title, blood_type, city, urgency_level, created_at, updated_at)
                    values (?, 'Annonce test', 'O_POS', 'Rabat', 'NORMAL', utc_timestamp(6), utc_timestamp(6))
                    """, senderId);
            Long requestId = jdbc.queryForObject("select last_insert_id()", Long.class);

            String send = """
                    insert into interactions (sender_id, receiver_id, blood_request_id, type, created_at, updated_at)
                    values (?, ?, ?, 'SOLICITATION', utc_timestamp(6), utc_timestamp(6))
                    """;
            for (Long linkedRequestId : new Long[] {requestId, null}) {
                jdbc.update(send, senderId, receiverId, linkedRequestId);
                assertThrows(DuplicateKeyException.class,
                        () -> jdbc.update(send, senderId, receiverId, linkedRequestId));
                assertEquals(1, jdbc.update("""
                        update interactions set status = 'REJECTED', updated_at = utc_timestamp(6)
                        where sender_id = ? and receiver_id = ? and blood_request_id <=> ? and status = 'PENDING'
                        """, senderId, receiverId, linkedRequestId));
                jdbc.update(send, senderId, receiverId, linkedRequestId);
                assertEquals(2, jdbc.queryForObject("""
                        select count(*) from interactions where sender_id = ? and receiver_id = ? and blood_request_id <=> ?
                        """, Integer.class, senderId, receiverId, linkedRequestId));
            }
        });
    }

    private static Jwt jwt(boolean verified) {
        return Jwt.withTokenValue("fixture").header("alg", "RS256")
                .subject("fixture_" + UUID.randomUUID()).claim("email_verified", verified).build();
    }
}
