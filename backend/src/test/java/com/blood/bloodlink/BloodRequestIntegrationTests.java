package com.blood.bloodlink;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.blood.bloodlink.dto.BloodRequestDto.RequestStatusPatch;
import com.blood.bloodlink.dto.OnboardingRequest;
import com.blood.bloodlink.enums.RequestStatus;
import com.blood.bloodlink.enums.UserMode;
import com.blood.bloodlink.exception.ApiException;
import com.blood.bloodlink.service.BloodRequestService;
import com.blood.bloodlink.service.ModerationService;
import com.blood.bloodlink.service.UserService;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.context.WebApplicationContext;

class BloodRequestIntegrationTests {
    private static final String API = "/api/requests";
    private static final String JSON = "application/json";
    private static final String WRITE = """
            {"title":" Recherche de donneurs ","bloodType":"O_POS","city":"Fès","urgencyLevel":"URGENT",
             "phone":"+212 600 000 000","description":" "}
            """;

    private static ConfigurableApplicationContext context;
    private final List<Long> accountIds = new ArrayList<>();
    private JdbcTemplate jdbc;
    private MockMvc mvc;
    private Account owner;
    private Account reader;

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
    void prepare() {
        jdbc = context.getBean(JdbcTemplate.class);
        mvc = MockMvcBuilders.webAppContextSetup((WebApplicationContext) context).apply(springSecurity()).build();
        owner = account("Auteur test", UserMode.DONOR);
        reader = account("Lecteur test", UserMode.REQUESTER);
    }

    @AfterEach
    void removeFixtures() {
        for (long id : accountIds) jdbc.update("delete from interactions where sender_id = ? or receiver_id = ?", id, id);
        for (long id : accountIds) jdbc.update("delete from blood_requests where requester_id = ?", id);
        for (long id : accountIds) jdbc.update("delete from users where id = ?", id);
    }

    @Test
    void publishesImmediatelyAndUsesTheCorrectProjectionAndConsent() throws Exception {
        mvc.perform(post(API).with(jwt().jwt(owner.token())).contentType(JSON).content(WRITE))
                .andExpect(status().isCreated()).andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.requesterId").value(is(owner.id()), Long.class))
                .andExpect(jsonPath("$.status").value("OPEN")).andExpect(jsonPath("$.title").value("Recherche de donneurs"))
                .andExpect(jsonPath("$.shareContact").value(false)).andExpect(jsonPath("$.moderatedHidden").value(false))
                .andExpect(jsonPath("$.phone").value("+212 600 000 000"))
                .andExpect(jsonPath("$.description").hasJsonPath()).andExpect(jsonPath("$.collectionCenter").hasJsonPath())
                .andExpect(jsonPath("$.createdAt").value(endsWith("Z")));
        long id = latestRequest(owner);
        mvc.perform(get(API + "/" + id).with(jwt().jwt(reader.token())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.requesterDisplayName").value("Auteur test"))
                .andExpect(jsonPath("$.phone").doesNotHaveJsonPath()).andExpect(jsonPath("$.contactEmail").doesNotHaveJsonPath())
                .andExpect(jsonPath("$.shareContact").doesNotHaveJsonPath()).andExpect(jsonPath("$.moderatedHidden").doesNotHaveJsonPath());
        mvc.perform(put(API + "/" + id).with(jwt().jwt(owner.token())).contentType(JSON)
                        .content(WRITE.replace("\"description\":\" \"", "\"shareContact\":true")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.shareContact").value(true));
        mvc.perform(get(API + "/" + id).with(jwt().jwt(reader.token())))
                .andExpect(jsonPath("$.phone").value("+212 600 000 000")).andExpect(jsonPath("$.contactEmail").doesNotHaveJsonPath());
        mvc.perform(get(API + "/" + id).with(jwt().jwt(owner.token())))
                .andExpect(jsonPath("$.shareContact").value(true)).andExpect(jsonPath("$.requesterDisplayName").doesNotHaveJsonPath());
        context.getBean(ModerationService.class).requestVisibility(id, true);
        mvc.perform(put(API + "/" + id).with(jwt().jwt(owner.token())).contentType(JSON)
                        .content(WRITE.replace("\"phone\":\"+212 600 000 000\",", "")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.shareContact").value(false))
                .andExpect(jsonPath("$.phone").hasJsonPath()).andExpect(jsonPath("$.phone").isEmpty())
                .andExpect(jsonPath("$.moderatedHidden").value(true)).andExpect(jsonPath("$.status").value("OPEN"));
        mvc.perform(get(API + "/" + id).with(jwt().jwt(reader.token()))).andExpect(status().isNotFound());
    }

    @Test
    void filtersAndPaginatesPublicAndPersonalListsBeforeProjecting() throws Exception {
        long first = create(owner);
        long second = create(owner);
        long hidden = create(owner);
        long closed = create(owner);
        long suspended = create(account("Suspendu test", UserMode.DONOR));
        create(reader, WRITE.replace("O_POS", "AB_NEG"));
        create(reader, WRITE.replace("URGENT", "NORMAL"));
        jdbc.update("update blood_requests set created_at='2026-01-01 10:00:00.123456' where id in (?,?)", first, second);
        jdbc.update("update blood_requests set moderated_hidden=true where id=?", hidden);
        jdbc.update("update blood_requests set status='CLOSED' where id=?", closed);
        jdbc.update("update users set account_status='SUSPENDED' where id=(select requester_id from blood_requests where id=?)", suspended);

        mvc.perform(get(API).with(jwt().jwt(owner.token())).param("bloodType", "O_POS").param("city", " fÈs ")
                        .param("urgencyLevel", "URGENT").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2)).andExpect(jsonPath("$.items[0].id").value(is(second), Long.class))
                .andExpect(jsonPath("$.items[0].phone").doesNotHaveJsonPath()).andExpect(jsonPath("$.items[0].shareContact").doesNotHaveJsonPath());
        mvc.perform(get(API).with(jwt().jwt(reader.token())).param("bloodType", "O_POS").param("urgencyLevel", "URGENT")
                        .param("page", "1").param("size", "1"))
                .andExpect(jsonPath("$.items[0].id").value(is(first), Long.class));
        mvc.perform(get(API).with(jwt().jwt(reader.token())).param("city", "Fes"))
                .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get(API + "/me").with(jwt().jwt(owner.token())).param("bloodType", "O_POS").param("city", "fÈs")
                        .param("urgencyLevel", "URGENT").param("size", "2"))
                .andExpect(jsonPath("$.items.length()").value(2)).andExpect(jsonPath("$.totalElements").value(4))
                .andExpect(jsonPath("$.items[0].phone").value("+212 600 000 000"));
        mvc.perform(get(API + "/me").with(jwt().jwt(owner.token())).param("page", "2147483647").param("size", "100"))
                .andExpect(jsonPath("$.items").isEmpty()).andExpect(jsonPath("$.totalElements").value(4));
        mvc.perform(get(API).with(jwt().jwt(reader.token())).param("page", "2147483647").param("size", "100"))
                .andExpect(jsonPath("$.items").isEmpty()).andExpect(jsonPath("$.totalElements").value(4));
        for (long denied : new long[] {hidden, closed, suspended}) {
            mvc.perform(get(API + "/" + denied).with(jwt().jwt(reader.token())))
                    .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        }
        mvc.perform(get(API + "/" + closed).with(jwt().jwt(owner.token())))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
    }

    @Test
    void rejectsInvalidInputAndUnauthorizedOperations() throws Exception {
        long id = create(owner);
        String path = API + "/" + id;
        var admin = account("Admin test", UserMode.DONOR);
        var suspended = account("Suspendu test", UserMode.DONOR);
        jdbc.update("update users set role='ADMIN' where id=?", admin.id());
        jdbc.update("update users set account_status='SUSPENDED' where id=?", suspended.id());

        for (String invalid : List.of("{", "[]", WRITE.replace("\"title\":", "\"requesterId\":9,\"title\":"),
                WRITE.replace("\"title\":", "\"moderatedHidden\":true,\"title\":"),
                WRITE.replace("\"O_POS\"", "\"invalid\""), WRITE.replace("\"URGENT\"", "null"))) {
            mvc.perform(post(API).with(jwt().jwt(owner.token())).contentType(JSON).content(invalid))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
        }
        mvc.perform(post(API).with(jwt().jwt(owner.token())).contentType("text/plain").content(WRITE))
                .andExpect(status().isUnsupportedMediaType()).andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
        mvc.perform(get(API).with(jwt().jwt(owner.token())).param("city", "Fès", "Rabat"))
                .andExpect(status().isBadRequest());
        mvc.perform(get(API).with(jwt().jwt(owner.token())).param("sort", "city")).andExpect(status().isBadRequest());
        mvc.perform(get(API + "/9007199254740992").with(jwt().jwt(owner.token()))).andExpect(status().isBadRequest());
        mvc.perform(put(path).with(jwt().jwt(reader.token())).contentType(JSON).content(WRITE))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(patch(path + "/status").with(jwt().jwt(reader.token())).contentType(JSON).content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("NOT_FOUND"));
        mvc.perform(get(API).with(jwt().jwt(admin.token()))).andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("FORBIDDEN"));
        mvc.perform(post(API).with(jwt().jwt(suspended.token())).contentType(JSON).content(WRITE))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCOUNT_SUSPENDED"));
        mvc.perform(get(API)).andExpect(status().isUnauthorized()).andExpect(header().string("WWW-Authenticate", "Bearer"));
        mvc.perform(get(API).with(jwt().jwt(token(false))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("EMAIL_NOT_VERIFIED"));
        mvc.perform(get(API).with(jwt().jwt(token(true))))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ONBOARDING_REQUIRED"));
    }

    @Test
    void closesAtomicallyAndOnlyCancelsLinkedPendingInteractions() throws Exception {
        long id = create(owner);
        long another = create(owner);
        long pending = interaction(id, "PENDING");
        long accepted = interaction(id, "ACCEPTED");
        long unrelated = interaction(another, "PENDING");
        long unlinked = interaction(null, "PENDING");
        var service = context.getBean(BloodRequestService.class);
        var tx = new TransactionTemplate(context.getBean(PlatformTransactionManager.class));
        assertThrows(IllegalStateException.class, () -> tx.executeWithoutResult(result -> {
            service.finish(owner.id(), id, new RequestStatusPatch(RequestStatus.CLOSED));
            assertEquals("CLOSED", requestStatus(id));
            assertEquals("CANCELLED", interactionStatus(pending));
            throw new IllegalStateException("rollback fixture");
        }));
        assertEquals("OPEN", requestStatus(id));
        assertEquals("PENDING", interactionStatus(pending));

        mvc.perform(patch(API + "/" + id + "/status").with(jwt().jwt(owner.token())).contentType(JSON)
                        .content("{\"status\":\"OPEN\"}")).andExpect(status().isBadRequest());
        mvc.perform(patch(API + "/" + id + "/status").with(jwt().jwt(owner.token())).contentType(JSON)
                        .content("{\"status\":\"CLOSED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CLOSED"));
        assertEquals("CANCELLED", interactionStatus(pending));
        assertEquals(jdbc.queryForObject("select updated_at from blood_requests where id=?", LocalDateTime.class, id),
                jdbc.queryForObject("select updated_at from interactions where id=?", LocalDateTime.class, pending));
        assertEquals("ACCEPTED", interactionStatus(accepted));
        assertEquals("PENDING", interactionStatus(unrelated));
        assertEquals("PENDING", interactionStatus(unlinked));
        mvc.perform(patch(API + "/" + another + "/status").with(jwt().jwt(owner.token())).contentType(JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("CANCELLED"));
        assertEquals("CANCELLED", interactionStatus(unrelated));
        mvc.perform(patch(API + "/" + id + "/status").with(jwt().jwt(owner.token())).contentType(JSON)
                        .content("{\"status\":\"CANCELLED\"}"))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
        mvc.perform(put(API + "/" + id).with(jwt().jwt(owner.token())).contentType(JSON).content(WRITE))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }

    @Test
    void serializesConcurrentFinishesAndKeepsModerationIndependentOfEdits() throws Exception {
        long id = create(owner);
        long pending = interaction(id, "PENDING");
        var start = new CyclicBarrier(2);
        var pool = Executors.newFixedThreadPool(2);
        try {
            var close = pool.submit(() -> finishConcurrently(id, RequestStatus.CLOSED, start));
            var cancel = pool.submit(() -> finishConcurrently(id, RequestStatus.CANCELLED, start));
            String closeResult = close.get(20, TimeUnit.SECONDS);
            String cancelResult = cancel.get(20, TimeUnit.SECONDS);
            assertEquals(Set.of("INVALID_TRANSITION", requestStatus(id)), Set.of(closeResult, cancelResult));
            assertEquals("CANCELLED", interactionStatus(pending));

            long open = create(owner);
            var race = new CyclicBarrier(2);
            var edit = pool.submit(() -> {
                race.await(10, TimeUnit.SECONDS);
                return mvc.perform(put(API + "/" + open).with(jwt().jwt(owner.token())).contentType(JSON)
                        .content(WRITE.replace("Recherche de donneurs", "Annonce éditée"))).andReturn().getResponse().getStatus();
            });
            var hide = pool.submit(() -> {
                race.await(10, TimeUnit.SECONDS);
                return context.getBean(ModerationService.class).requestVisibility(open, true).moderatedHidden();
            });
            assertEquals(200, edit.get(20, TimeUnit.SECONDS));
            assertTrue(hide.get(20, TimeUnit.SECONDS));
            mvc.perform(get(API + "/" + open).with(jwt().jwt(owner.token())))
                    .andExpect(jsonPath("$.title").value("Annonce éditée")).andExpect(jsonPath("$.moderatedHidden").value(true));
        } finally {
            pool.shutdownNow();
        }
    }

    private String finishConcurrently(long id, RequestStatus status, CyclicBarrier start) throws Exception {
        start.await(10, TimeUnit.SECONDS);
        try {
            return context.getBean(BloodRequestService.class).finish(owner.id(), id, new RequestStatusPatch(status)).status().name();
        } catch (ApiException exception) {
            return exception.code();
        }
    }

    private Account account(String name, UserMode mode) {
        Jwt token = token(true);
        long id = context.getBean(UserService.class).onboard(token, new OnboardingRequest(mode, name)).user().id();
        accountIds.add(id);
        return new Account(id, token);
    }

    private static Jwt token(boolean verified) {
        return Jwt.withTokenValue("fixture").header("alg", "RS256")
                .subject("req_fixture_" + UUID.randomUUID()).claim("email_verified", verified).build();
    }

    private long create(Account actor) throws Exception {
        return create(actor, WRITE);
    }

    private long create(Account actor, String body) throws Exception {
        mvc.perform(post(API).with(jwt().jwt(actor.token())).contentType(JSON).content(body)).andExpect(status().isCreated());
        return latestRequest(actor);
    }

    private long latestRequest(Account actor) {
        return jdbc.queryForObject("select max(id) from blood_requests where requester_id = ?", Long.class, actor.id());
    }

    private long interaction(Long requestId, String status) {
        jdbc.update("""
                insert into interactions (sender_id,receiver_id,blood_request_id,type,status,created_at,updated_at)
                values (?, ?, ?, 'SOLICITATION', ?, utc_timestamp(6), utc_timestamp(6))
                """, owner.id(), reader.id(), requestId, status);
        return jdbc.queryForObject("select max(id) from interactions where sender_id=?", Long.class, owner.id());
    }

    private String requestStatus(long id) {
        return jdbc.queryForObject("select status from blood_requests where id=?", String.class, id);
    }

    private String interactionStatus(long id) {
        return jdbc.queryForObject("select status from interactions where id=?", String.class, id);
    }

    private record Account(long id, Jwt token) {}
}
