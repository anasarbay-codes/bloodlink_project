package com.blood.bloodlink;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.blood.bloodlink.dto.BloodRequestDto.RequestStatusPatch;
import com.blood.bloodlink.dto.InteractionDto.*;
import com.blood.bloodlink.dto.OnboardingRequest;
import com.blood.bloodlink.enums.*;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.service.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

class InteractionIntegrationTests {
    private static final String API = "/api/interactions";
    private static final String JSON = "application/json";
    private static final String EMAIL = "{\"consent\":true,\"contactEmail\":\"fixture@example.test\"}";
    private static final String PHONE = "{\"consent\":true,\"phone\":\"1234567\"}";
    private static ConfigurableApplicationContext context;

    private final List<Account> fixtures = new ArrayList<>();
    private MockMvc mvc;
    private JdbcTemplate jdbc;
    private InteractionService interactions;
    private BloodRequestService requests;
    private ModerationService moderation;
    private Account requester;
    private Account donor;
    private Account outsider;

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

    @BeforeEach
    void setup() throws Exception {
        mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).apply(springSecurity()).build();
        jdbc = context.getBean(JdbcTemplate.class);
        interactions = context.getBean(InteractionService.class);
        requests = context.getBean(BloodRequestService.class);
        moderation = context.getBean(ModerationService.class);
        // Opposite UI modes demonstrate that authorizations are based on local roles and resources.
        requester = account("Demandeur fixture", UserMode.DONOR);
        donor = account("Donneur fixture", UserMode.REQUESTER);
        outsider = account("Tiers fixture", UserMode.REQUESTER);
        mvc.perform(put("/api/donors/me").with(jwt().jwt(donor.token())).contentType(JSON)
                        .content("{\"bloodType\":\"O_POS\",\"city\":\"Fès\",\"available\":true,\"phone\":\"1234567\",\"shareContact\":true}"))
                .andExpect(status().isCreated());
    }

    @AfterEach
    void cleanup() {
        for (var account : fixtures) {
            long id = account.id();
            jdbc.update("""
                    delete from interaction_contact_shares where interaction_id in
                        (select id from interactions where sender_id=? or receiver_id=?)
                    """, id, id);
            jdbc.update("delete from interactions where sender_id=? or receiver_id=?", id, id);
        }
        for (var account : fixtures) {
            jdbc.update("delete from blood_requests where requester_id=?", account.id());
            jdbc.update("delete from donor_profiles where user_id=?", account.id());
            jdbc.update("delete from users where id=?", account.id());
        }
    }

    @Test
    void createsBothTypesAndPaginatesDirectionWithParticipantOnlyProjection() throws Exception {
        long request = request(requester);
        long unlinked = create(requester, solicitation(donor.id(), null));
        long linked = create(requester, solicitation(donor.id(), request));
        mvc.perform(post(API).with(jwt().jwt(donor.token())).contentType(JSON).content(offer(request)))
                .andExpect(status().isCreated()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.senderId").value(is(donor.id()), Long.class))
                .andExpect(jsonPath("$.receiverId").value(is(requester.id()), Long.class))
                .andExpect(jsonPath("$.senderDisplayName").value("Donneur fixture"))
                .andExpect(jsonPath("$.receiverDisplayName").value("Demandeur fixture"))
                .andExpect(jsonPath("$.createdAt").value(endsWith("Z")))
                .andExpect(jsonPath("$.updatedAt").value(endsWith("Z")))
                .andExpect(jsonPath("$.phone").doesNotHaveJsonPath());
        jdbc.update("update interactions set created_at='2026-01-01 00:00:01' where id in (?,?)", unlinked, linked);
        mvc.perform(get(API).with(jwt().jwt(donor.token())).param("direction", "received").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[0].id").value(is(linked), Long.class));
        mvc.perform(get(API).with(jwt().jwt(requester.token())).param("direction", "sent")
                        .param("page", "1").param("size", "1"))
                .andExpect(jsonPath("$.items[0].id").value(is(unlinked), Long.class))
                .andExpect(jsonPath("$.items[0].bloodRequestId").hasJsonPath())
                .andExpect(jsonPath("$.items[0].bloodRequestId").isEmpty())
                .andExpect(jsonPath("$.items[0].message").hasJsonPath())
                .andExpect(jsonPath("$.items[0].contactEmail").doesNotHaveJsonPath());
        mvc.perform(get(API).with(jwt().jwt(outsider.token())).param("direction", "received"))
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void enforcesEligibilityAndRejectsInaccessibleReferencesBeforeOtherBusinessConflicts() throws Exception {
        long own = request(requester);
        long other = request(outsider);
        failure(createAction(requester, solicitation(requester.id(), null)), 400, "SELF_INTERACTION");
        failure(createAction(requester, offer(own)), 400, "SELF_INTERACTION");
        failure(createAction(requester, solicitation(donor.id(), other)), 404, "NOT_FOUND");
        failure(createAction(requester, solicitation(outsider.id(), null)), 404, "NOT_FOUND");
        failure(createAction(outsider, offer(own)), 409, "INTERACTION_NOT_ALLOWED");
        moderation.requestVisibility(own, true);
        failure(createAction(outsider, offer(own)), 404, "NOT_FOUND");
        failure(createAction(requester, solicitation(donor.id(), own)), 404, "NOT_FOUND");
        moderation.requestVisibility(own, false);
        jdbc.update("update donor_profiles set available=false,published=false where user_id=?", donor.id());
        failure(createAction(requester, solicitation(donor.id(), null)), 404, "NOT_FOUND");
        long pendingOffer = create(donor, offer(own));
        moderation.donorVisibility(donor.id(), true);
        failure(createAction(donor, offer(own)), 409, "INTERACTION_NOT_ALLOWED");
        failure(patchStatus(requester, pendingOffer, "ACCEPTED"), 409, "INTERACTION_NOT_ALLOWED");
        patchStatus(requester, pendingOffer, "REJECTED").andExpect(status().isOk());
        moderation.accountStatus(requester.id(), AccountStatus.SUSPENDED);
        failure(createAction(donor, offer(own)), 404, "NOT_FOUND");
    }

    @Test
    void isolatesTransitionsAllowsRejectionAndCancellationAfterPeerSuspension() throws Exception {
        long unlinked = create(requester, solicitation(donor.id(), null));
        long linked = create(requester, solicitation(donor.id(), request(requester)));
        failure(patchStatus(outsider, unlinked, "ACCEPTED"), 404, "NOT_FOUND");
        failure(patchStatus(requester, unlinked, "REJECTED"), 403, "FORBIDDEN");
        failure(patchStatus(donor, unlinked, "CANCELLED"), 403, "FORBIDDEN");
        moderation.accountStatus(requester.id(), AccountStatus.SUSPENDED);
        failure(patchStatus(donor, unlinked, "ACCEPTED"), 409, "INTERACTION_NOT_ALLOWED");
        failure(patchStatus(requester, linked, "CANCELLED"), 403, "ACCOUNT_SUSPENDED");
        patchStatus(donor, unlinked, "REJECTED").andExpect(status().isOk());
        failure(patchStatus(donor, unlinked, "ACCEPTED"), 409, "INVALID_TRANSITION");
        moderation.accountStatus(requester.id(), AccountStatus.ACTIVE);
        moderation.accountStatus(donor.id(), AccountStatus.SUSPENDED);
        patchStatus(requester, linked, "CANCELLED").andExpect(status().isOk());
        assertEquals("CANCELLED", interactionStatus(linked));
    }

    @Test
    void rejectsSequentialAndConcurrentDuplicatesAndAllowsNewPendingAfterFinal() throws Exception {
        long request = request(requester);
        for (Long reference : Arrays.asList(null, request)) {
            var values = new InteractionWrite(InteractionType.SOLICITATION, donor.id(), reference, null);
            List<String> replies = race(
                    () -> outcome(() -> interactions.create(requester.id(), values)),
                    () -> outcome(() -> interactions.create(requester.id(), values)));
            assertEquals(Set.of("OK", "DUPLICATE_INTERACTION"), new HashSet<>(replies));
            long existing = latest(requester);
            failure(createAction(requester, solicitation(donor.id(), reference)), 409, "DUPLICATE_INTERACTION");
            patchStatus(donor, existing, "REJECTED").andExpect(status().isOk());
            long fresh = create(requester, solicitation(donor.id(), reference));
            assertEquals("PENDING", interactionStatus(fresh));
            assertEquals("REJECTED", interactionStatus(existing));
        }
    }

    @Test
    void serializesCreationAndAcceptanceWithClosureAndRollsBackBothWrites() throws Exception {
        long creating = request(requester);
        var offer = new InteractionWrite(InteractionType.OFFER, null, creating, null);
        List<String> creation = race(
                () -> outcome(() -> interactions.create(donor.id(), offer)),
                () -> outcome(() -> requests.finish(requester.id(), creating, new RequestStatusPatch(RequestStatus.CLOSED))));
        assertEquals("OK", creation.get(1));
        assertTrue(Set.of("OK", "NOT_FOUND").contains(creation.get(0)));
        assertEquals(0, jdbc.queryForObject(
                "select count(*) from interactions where blood_request_id=? and status='PENDING'", Integer.class, creating));
        assertEquals(creation.get(0).equals("OK") ? 1 : 0, jdbc.queryForObject(
                "select count(*) from interactions where blood_request_id=? and status='CANCELLED'", Integer.class, creating));

        long accepting = request(requester);
        long historical = create(donor, offer(accepting));
        patchStatus(requester, historical, "ACCEPTED").andExpect(status().isOk());
        long pending = create(donor, offer(accepting));
        var tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        tx.executeWithoutResult(status -> {
            requests.finish(requester.id(), accepting, new RequestStatusPatch(RequestStatus.CLOSED));
            assertEquals("CANCELLED", interactionStatus(pending));
            status.setRollbackOnly();
        });
        assertEquals("OPEN", jdbc.queryForObject("select status from blood_requests where id=?", String.class, accepting));
        assertEquals("PENDING", interactionStatus(pending));
        var accept = new InteractionStatusPatch(InteractionStatus.ACCEPTED);
        List<String> acceptance = race(
                () -> outcome(() -> interactions.finish(requester.id(), pending, accept)),
                () -> outcome(() -> requests.finish(requester.id(), accepting, new RequestStatusPatch(RequestStatus.CANCELLED))));
        assertEquals("OK", acceptance.get(1));
        assertTrue(Set.of("OK", "INVALID_TRANSITION").contains(acceptance.get(0)));
        assertEquals(acceptance.get(0).equals("OK") ? "ACCEPTED" : "CANCELLED", interactionStatus(pending));
        assertEquals("ACCEPTED", interactionStatus(historical));

        long unlinked = create(requester, solicitation(donor.id(), null));
        List<String> decisions = race(
                () -> outcome(() -> interactions.finish(donor.id(), unlinked, accept)),
                () -> outcome(() -> interactions.finish(requester.id(), unlinked,
                        new InteractionStatusPatch(InteractionStatus.CANCELLED))));
        assertEquals(Set.of("OK", "INVALID_TRANSITION"), new HashSet<>(decisions));
        assertEquals(decisions.get(0).equals("OK") ? "ACCEPTED" : "CANCELLED", interactionStatus(unlinked));
    }

    @Test
    void sharesOnlyExplicitContactsAndPurgesBothDirectionsTransactionally() throws Exception {
        long id = create(requester, solicitation(donor.id(), null));
        String contact = API + "/" + id + "/contact-share";
        failure(contactRead(donor, contact), 409, "INVALID_TRANSITION");
        failure(contactPut(donor, contact, EMAIL), 409, "INVALID_TRANSITION");
        patchStatus(donor, id, "ACCEPTED").andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").doesNotHaveJsonPath());
        failure(contactRead(requester, contact), 404, "NOT_FOUND");
        failure(contactPut(donor, contact, "{\"consent\":false,\"phone\":\"1234567\"}"), 400, "VALIDATION_ERROR");
        contactPut(donor, contact, EMAIL).andExpect(status().isNoContent())
                .andExpect(header().string("Cache-Control", "no-store")).andExpect(content().string(""));
        failure(contactRead(donor, contact), 404, "NOT_FOUND");
        failure(contactRead(outsider, contact), 404, "NOT_FOUND");
        failure(contactPut(outsider, contact, PHONE), 404, "NOT_FOUND");
        contactRead(requester, contact).andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.fromUserId").value(is(donor.id()), Long.class))
                .andExpect(jsonPath("$.contactEmail").value("fixture@example.test"))
                .andExpect(jsonPath("$.phone").doesNotHaveJsonPath());
        contactPut(donor, contact, PHONE).andExpect(status().isNoContent());
        contactRead(requester, contact).andExpect(jsonPath("$.phone").value("1234567"))
                .andExpect(jsonPath("$.contactEmail").doesNotHaveJsonPath());
        contactPut(requester, contact, EMAIL).andExpect(status().isNoContent());
        mvc.perform(delete(contact).with(jwt().jwt(donor.token()))).andExpect(status().isNoContent())
                .andExpect(header().string("Cache-Control", "no-store"));
        failure(contactRead(requester, contact), 404, "NOT_FOUND");
        contactRead(donor, contact).andExpect(jsonPath("$.contactEmail").value("fixture@example.test"));
        contactPut(donor, contact, PHONE).andExpect(status().isNoContent());

        var tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        tx.executeWithoutResult(status -> {
            moderation.accountStatus(donor.id(), AccountStatus.SUSPENDED);
            assertEquals(0, shareCount(id));
            status.setRollbackOnly();
        });
        assertEquals(2, shareCount(id));
        contactRead(requester, contact).andExpect(status().isOk());
        moderation.accountStatus(donor.id(), AccountStatus.SUSPENDED);
        assertEquals(0, shareCount(id));
        failure(contactRead(requester, contact), 404, "NOT_FOUND");
        failure(contactPut(requester, contact, EMAIL), 409, "INTERACTION_NOT_ALLOWED");
        mvc.perform(delete(contact).with(jwt().jwt(requester.token()))).andExpect(status().isNoContent());
        failure(mvc.perform(delete(contact).with(jwt().jwt(outsider.token()))), 404, "NOT_FOUND");
        moderation.accountStatus(donor.id(), AccountStatus.ACTIVE);
        failure(contactRead(requester, contact), 404, "NOT_FOUND");
        contactPut(donor, contact, EMAIL).andExpect(status().isNoContent());
        contactRead(requester, contact).andExpect(status().isOk());
        List<String> suspension = race(
                () -> outcome(() -> interactions.replaceContact(requester.id(), id, new ContactShareWrite("1234567", null))),
                () -> outcome(() -> moderation.accountStatus(donor.id(), AccountStatus.SUSPENDED)));
        assertEquals("OK", suspension.get(1));
        assertTrue(Set.of("OK", "INTERACTION_NOT_ALLOWED").contains(suspension.get(0)));
        assertEquals(0, shareCount(id));
    }

    @Test
    void enforcesGlobalGuardsStrictQueriesAndDeleteCors() throws Exception {
        var admin = account("Admin fixture", UserMode.DONOR);
        jdbc.update("update users set role='ADMIN' where id=?", admin.id());
        for (String path : List.of(API + "?direction=received", "/api/requests")) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
            failure(mvc.perform(get(path).with(jwt().jwt(admin.token()))), 403, "FORBIDDEN");
            mvc.perform(get(path).with(jwt().jwt(outsider.token()))).andExpect(status().isOk());
        }
        failure(mvc.perform(get(API).with(jwt().jwt(donor.token()))), 400, "VALIDATION_ERROR");
        failure(mvc.perform(get(API).with(jwt().jwt(donor.token())).param("direction", "received", "sent")), 400, "VALIDATION_ERROR");
        failure(mvc.perform(post(API).with(jwt().jwt(donor.token())).contentType("text/plain").content("{}")), 415, "UNSUPPORTED_MEDIA_TYPE");
        mvc.perform(options(API + "/1/contact-share").header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "DELETE"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Methods",
                        org.hamcrest.Matchers.containsString("DELETE")));
        mvc.perform(options("/api/requests/1").header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "DELETE")).andExpect(status().isForbidden());
    }

    private Account account(String name, UserMode mode) {
        var token = Jwt.withTokenValue("fixture").header("alg", "RS256").subject("interaction_fixture_" + UUID.randomUUID())
                .claim("email_verified", true).build();
        long id = context.getBean(UserService.class).onboard(token, new OnboardingRequest(mode, name)).user().id();
        var account = new Account(id, token);
        fixtures.add(account);
        return account;
    }

    private long request(Account owner) throws Exception {
        mvc.perform(post("/api/requests").with(jwt().jwt(owner.token())).contentType(JSON)
                        .content("{\"title\":\"Annonce fixture\",\"bloodType\":\"O_POS\",\"city\":\"Fès\",\"urgencyLevel\":\"NORMAL\"}"))
                .andExpect(status().isCreated());
        return jdbc.queryForObject("select max(id) from blood_requests where requester_id=?", Long.class, owner.id());
    }

    private long create(Account actor, String body) throws Exception {
        createAction(actor, body).andExpect(status().isCreated());
        return latest(actor);
    }

    private ResultActions createAction(Account actor, String body) throws Exception {
        return mvc.perform(post(API).with(jwt().jwt(actor.token())).contentType(JSON).content(body));
    }

    private ResultActions patchStatus(Account actor, long id, String state) throws Exception {
        return mvc.perform(patch(API + "/" + id + "/status").with(jwt().jwt(actor.token()))
                .contentType(JSON).content("{\"status\":\"" + state + "\"}"));
    }

    private ResultActions contactRead(Account account, String path) throws Exception {
        return mvc.perform(get(path).with(jwt().jwt(account.token())));
    }

    private ResultActions contactPut(Account account, String path, String body) throws Exception {
        return mvc.perform(put(path).with(jwt().jwt(account.token())).contentType(JSON).content(body));
    }

    private long latest(Account actor) {
        return jdbc.queryForObject("select max(id) from interactions where sender_id=?", Long.class, actor.id());
    }

    private String interactionStatus(long id) {
        return jdbc.queryForObject("select status from interactions where id=?", String.class, id);
    }

    private int shareCount(long id) {
        return jdbc.queryForObject("select count(*) from interaction_contact_shares where interaction_id=?", Integer.class, id);
    }

    private static String solicitation(long receiver, Long request) {
        return "{\"type\":\"SOLICITATION\",\"receiverId\":" + receiver + ",\"bloodRequestId\":" + request + "}";
    }

    private static String offer(long request) { return "{\"type\":\"OFFER\",\"bloodRequestId\":" + request + "}"; }

    private static void failure(ResultActions result, int status, String code) throws Exception {
        result.andExpect(status().is(status)).andExpect(jsonPath("$.code").value(code));
    }

    private static String outcome(Runnable action) {
        try {
            action.run();
            return "OK";
        } catch (ApiException exception) {
            return exception.code();
        }
    }

    private static List<String> race(Callable<String> first, Callable<String> second) throws Exception {
        var gate = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var a = pool.submit(() -> { gate.await(10, TimeUnit.SECONDS); return first.call(); });
            var b = pool.submit(() -> { gate.await(10, TimeUnit.SECONDS); return second.call(); });
            return List.of(a.get(20, TimeUnit.SECONDS), b.get(20, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    private record Account(long id, Jwt token) {}
}
