package eiu.officehours;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.settings.JwtProperties;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.model.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.*;

import tools.jackson.databind.*;

import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;

@SpringBootTest(
        classes = eiu.officehours.web.OfficeHoursApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "app.load-dotenv=false",
            "spring.jpa.properties.hibernate.generate_statistics=false"
        })
@ActiveProfiles("test")
@Import(AllocationIntegrationTest.FixedTimeConfiguration.class)
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class AllocationIntegrationTest {
    static final Instant NOW = Instant.parse("2026-10-26T00:00:00Z");

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedTimeConfiguration {
        @Bean
        @Primary
        TestClock waitlistTestClock() {
            return new TestClock();
        }
    }

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        String url = System.getenv("OFFICEHOURS_TEST_DB_URL");
        if (!URI.create(url.substring(5)).getPath().endsWith("_test"))
            throw new IllegalStateException("Dedicated test DB required");
        registry.add("spring.datasource.url", () -> url);
    }

    @LocalServerPort int port;
    @Autowired UserRepository users;
    @Autowired SemesterRepository semesters;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtEncoder encoder;
    @Autowired JwtProperties properties;
    @Autowired ObjectMapper mapper;
    @Autowired jakarta.persistence.EntityManagerFactory entityManagerFactory;
    final HttpClient client = HttpClient.newHttpClient();
    final List<UUID> accounts = new ArrayList<>();
    final List<UUID> terms = new ArrayList<>();
    User student, otherStudent, lecturer, otherLecturer, admin;
    Semester semester;

    static class TestClock extends Clock {
        volatile Instant current = NOW;

        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        public Clock withZone(ZoneId zone) {
            return Clock.fixed(current, zone);
        }

        public Instant instant() {
            return current;
        }
    }

    @Autowired TestClock clock;
    @Autowired eiu.officehours.application.service.WaitlistService waitlists;
    @Autowired eiu.officehours.application.settings.WaitlistProperties settings;

    @Autowired
    eiu.officehours.application.service.NotificationDeliveryPreparationService preparation;

    @Autowired NotificationDeliveryRepository deliveries;
    User winner;
    @Autowired eiu.officehours.application.service.AllocationAuditService audit;
    @Autowired eiu.officehours.application.service.AllocationEngine engine;

    @BeforeEach
    void setup() {
        jdbc.update("update allocation_policies set is_active=false");
        jdbc.update("update allocation_policies set is_active=true where name='FCFS'");
        jdbc.update("update allocation_policies set config='{}'");
        clock.current = NOW;
        settings.setMaxActivePerSlot(200);
        settings.setBatchSize(20);
        winner = account(UserRole.STUDENT, "Winner");
        student = account(UserRole.STUDENT, "Student");
        otherStudent = account(UserRole.STUDENT, "Other student");
        lecturer = account(UserRole.LECTURER, "P7 Alice");
        otherLecturer = account(UserRole.LECTURER, "P7 Bob");
        admin = account(UserRole.ADMIN, "Admin");
        semester =
                semesters.saveAndFlush(
                        Semester.builder()
                                .name("P7")
                                .startDate(LocalDate.of(2026, 10, 1))
                                .endDate(LocalDate.of(2027, 1, 15))
                                .build());
        terms.add(semester.getId());
        jdbc.update("update semesters set is_active=false where is_active=true");
        jdbc.update("update semesters set is_active=true where id=?", semester.getId());
    }

    @AfterEach
    void cleanup() {
        jdbc.update("update allocation_policies set is_active=false");
        jdbc.update("update allocation_policies set is_active=true where name='FCFS'");
        jdbc.update("update allocation_policies set config='{}'");
        for (UUID id : accounts)
            jdbc.update("delete from bookings where student_id=? or lecturer_id=?", id, id);
        for (UUID id : accounts) jdbc.update("delete from slots where lecturer_id=?", id);
        for (UUID id : accounts) {
            jdbc.update("delete from availability_rules where lecturer_id=?", id);
            jdbc.update("delete from availability_exceptions where lecturer_id=?", id);
        }
        for (UUID id : terms) semesters.deleteById(id);
        for (UUID id : accounts) users.deleteById(id);
        accounts.clear();
        terms.clear();
    }

    @Test
    void policiesAreSeededScopedAndFixedNamesCannotBeDuplicated() throws Exception {
        JsonNode policies = json(get("/allocation-policies", admin), 200);
        assertEquals(4, policies.size());
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from allocation_policies where is_active=true",
                        Integer.class));
        assertEquals(403, get("/allocation-policies", student).statusCode());
        assertEquals(403, get("/allocation-events", lecturer).statusCode());
        assertError(
                send(
                        "POST",
                        "/allocation-policies",
                        admin,
                        Map.of("name", "FCFS", "config", Map.of()),
                        null),
                409,
                "ALLOCATION_POLICY_EXISTS");
        assertEquals(
                400,
                send(
                                "POST",
                                "/allocation-policies",
                                admin,
                                Map.of("name", "CUSTOM", "config", Map.of()),
                                null)
                        .statusCode());
    }

    @Test
    void strictConfigRejectsUnknownNegativeZeroSumNullAndWrongNumericType() throws Exception {
        UUID need = policy("NEED"), rr = policy("ROUND_ROBIN");
        for (Object config :
                List.of(
                        Map.of("needWeight", -1),
                        Map.of("needWeight", 0, "waitTimeWeight", 0),
                        Map.of("needWeight", "1"),
                        Map.of("randomWeight", 0.2),
                        List.of()))
            assertEquals(
                    422,
                    send(
                                    "PATCH",
                                    "/allocation-policies/" + need,
                                    admin,
                                    Map.of("config", config),
                                    null)
                            .statusCode());
        assertEquals(
                400,
                send("PATCH", "/allocation-policies/" + need, admin, Map.of(), null).statusCode());
        assertEquals(
                422,
                send(
                                "PATCH",
                                "/allocation-policies/" + rr,
                                admin,
                                Map.of("config", Map.of("maxPerWindow", 1.5)),
                                null)
                        .statusCode());
        assertEquals(
                422,
                send(
                                "PATCH",
                                "/allocation-policies/" + rr,
                                admin,
                                Map.of("config", Map.of("windowDays", 366)),
                                null)
                        .statusCode());
        JsonNode normalized =
                json(
                        send(
                                "PATCH",
                                "/allocation-policies/" + rr,
                                admin,
                                Map.of("config", Map.of()),
                                null),
                        200);
        assertEquals(30, normalized.get("config").get("windowDays").asInt());
        assertEquals(1, normalized.get("config").get("maxPerWindow").asInt());
    }

    @Test
    void concurrentActivationRetainsExactlyOneGlobalActivePolicy() throws Exception {
        assertEquals(
                List.of(200, 200),
                parallel(
                        () ->
                                send(
                                        "POST",
                                        "/allocation-policies/" + policy("NEED") + "/activate",
                                        admin,
                                        null,
                                        null),
                        () ->
                                send(
                                        "POST",
                                        "/allocation-policies/" + policy("HYBRID") + "/activate",
                                        admin,
                                        null,
                                        null)));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from allocation_policies where is_active=true",
                        Integer.class));
    }

    @Test
    void fcfsRunWritesEveryActiveCandidateAndReplayableSnapshot() throws Exception {
        UUID slot = occupied(), first = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        UUID second = join(slot, otherStudent);
        release(slot);
        JsonNode run = allocate(slot, 42);
        assertEquals("FCFS", run.get("policyName").asString());
        assertEquals(first.toString(), run.get("winnerEntryId").asString());
        assertEquals(2, run.get("candidateSnapshot").size());
        assertEquals(2, run.get("resultSnapshot").size());
        assertEquals(42, run.get("randomSeed").asInt());
        assertEquals("ADMIN_MANUAL", run.get("triggerType").asString());
        JsonNode events = json(get("/allocation-events?slotId=" + slot, admin), 200);
        assertEquals(2, events.get("totalElements").asInt());
        assertTrue(
                json(
                                send(
                                        "POST",
                                        "/allocation-runs/" + id(run) + "/replay",
                                        admin,
                                        null,
                                        null),
                                200)
                        .get("matches")
                        .asBoolean());
        assertEquals("WAITING", waitState(second));
        assertEquals(1, notificationCount(student, "waitlist.offered"));
        assertEquals(403, get("/allocation-runs/" + id(run), student).statusCode());
    }

    @Test
    void configAndStudentChangesDoNotChangeHistoricalReplay() throws Exception {
        activate("HYBRID", Map.of("needWeight", 0.5, "waitTimeWeight", 0.3, "fairnessWeight", 0.2));
        UUID slot = occupied();
        join(slot, student);
        join(slot, otherStudent);
        release(slot);
        JsonNode run = allocate(slot, -1234567);
        json(
                send(
                        "PATCH",
                        "/allocation-policies/" + policy("HYBRID"),
                        admin,
                        Map.of(
                                "config",
                                Map.of("fairnessWeight", 1, "needWeight", 0, "waitTimeWeight", 0)),
                        null),
                200);
        teaching(student);
        jdbc.update("update users set full_name='Renamed' where id=?", student.getId());
        clock.current = NOW.plusSeconds(90);
        JsonNode replay =
                json(
                        send("POST", "/allocation-runs/" + id(run) + "/replay", admin, null, null),
                        200);
        assertTrue(replay.get("matches").asBoolean());
        assertEquals(
                run.get("winnerEntryId").asString(), replay.get("replayedWinnerId").asString());
        assertEquals(
                0.5,
                json(get("/allocation-runs/" + id(run), admin), 200)
                        .get("policyConfig")
                        .get("needWeight")
                        .asDouble());
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () ->
                        jdbc.update(
                                "update allocation_runs set policy_config='{}' where id=?",
                                id(run)));
    }

    @Test
    void needUsesCompletedHistoryAndPrefersThisLecturerOverAnyFallback() throws Exception {
        activate("NEED", Map.of());
        UUID slot = occupied(), first = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        UUID second = join(slot, otherStudent);
        release(slot);
        history(lecturer, student, "2026-10-21T02:00:00Z", "COMPLETED");
        history(otherLecturer, student, "2026-10-25T02:00:00Z", "COMPLETED");
        history(lecturer, otherStudent, "2026-10-06T02:00:00Z", "COMPLETED");
        JsonNode run = allocate(slot, 7);
        assertEquals(second.toString(), run.get("winnerEntryId").asString());
        JsonNode input = run.get("candidateSnapshot").get(0);
        assertEquals(first.toString(), input.get("waitlistEntryId").asString());
        assertTrue(input.get("daysSinceLastMeetingThisLecturer").asDouble() > 4);
        assertTrue(input.get("daysSinceLastMeetingAnyLecturer").asDouble() < 1);
    }

    @Test
    void roundRobinCapsRealAccessAndCountsGroupOwnerOnlyOnce() throws Exception {
        activate("ROUND_ROBIN", Map.of("maxPerWindow", 1, "windowDays", 30));
        UUID slot = occupied(), first = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        UUID second = join(slot, otherStudent);
        release(slot);
        UUID previous = history(otherLecturer, student, "2026-10-22T02:00:00Z", "COMPLETED");
        jdbc.update(
                "insert into booking_participants(booking_id,student_id) values (?,?)",
                previous,
                student.getId());
        JsonNode run = allocate(slot, 7);
        assertEquals(second.toString(), run.get("winnerEntryId").asString());
        assertEquals(1, run.get("candidateSnapshot").get(0).get("recentAccessCount").asInt());
        assertEquals("ROUND_ROBIN_CAP", run.get("resultSnapshot").get(0).get("reason").asString());
        assertEquals("WAITING", waitState(first));
    }

    @Test
    void roundRobinCountsActiveOffersAcrossDifferentLecturers() throws Exception {
        UUID earlier = occupied();
        join(earlier, student);
        release(earlier);
        offer(earlier);
        activate("ROUND_ROBIN", Map.of());
        UUID later = slot(otherLecturer, "2026-10-29T02:00:00Z");
        jdbc.update("update slots set status='FULL' where id=?", later);
        join(later, student);
        jdbc.update("update slots set status='OPEN' where id=?", later);
        JsonNode run = allocate(later, 7);
        assertEquals("NO_ELIGIBLE", run.get("outcome").asString());
        assertTrue(run.get("winnerEntryId").isNull());
        assertEquals(1, run.get("candidateSnapshot").get(0).get("recentAccessCount").asInt());
    }

    @Test
    void conflictingCandidateIsAuditedAndEmptyPoolDoesNotInventWinner() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        teaching(student);
        JsonNode run = allocate(slot, 7);
        assertEquals("NO_ELIGIBLE", run.get("outcome").asString());
        assertEquals(
                "CURRENT_ELIGIBILITY", run.get("resultSnapshot").get(0).get("reason").asString());
        assertEquals("WAITING", waitState(entry));
        assertEquals(0, notificationCount(student, "waitlist.offered"));
        assertTrue(
                json(
                                send(
                                        "POST",
                                        "/allocation-runs/" + id(run) + "/replay",
                                        admin,
                                        null,
                                        null),
                                200)
                        .get("matches")
                        .asBoolean());
    }

    @Test
    void parallelManualRunsShareOneOfferAndDoNotExtendDeadlineOrRescore() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        assertEquals(
                List.of(200, 200),
                parallel(
                        () ->
                                send(
                                        "POST",
                                        "/slots/" + slot + "/run-allocation",
                                        admin,
                                        Map.of("seed", 11),
                                        null),
                        () ->
                                send(
                                        "POST",
                                        "/slots/" + slot + "/run-allocation",
                                        admin,
                                        Map.of("seed", 22),
                                        null)));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from allocation_runs where slot_id=?",
                        Integer.class,
                        slot));
        JsonNode run = allocate(slot, 33);
        assertEquals(entry.toString(), run.get("winnerEntryId").asString());
        assertEquals(1, notificationCount(student, "waitlist.offered"));
        assertEquals(2, eventCount(entry));
    }

    @Test
    void backgroundAndInstructorDispatchUseSameEngineAndStoreSystemTrigger() throws Exception {
        activate("NEED", Map.of());
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        waitlists.offerNextSystem(slot);
        UUID run =
                jdbc.queryForObject(
                        "select id from allocation_runs where slot_id=?", UUID.class, slot);
        JsonNode value = json(get("/allocation-runs/" + run, admin), 200);
        assertEquals("SYSTEM", value.get("triggerType").asString());
        assertEquals("NEED", value.get("policyName").asString());
        assertTrue(value.get("actorId").isNull());
        assertEquals(entry.toString(), value.get("winnerEntryId").asString());
        offer(slot);
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from allocation_runs where slot_id=?",
                        Integer.class,
                        slot));
    }

    @Test
    void fullWithdrawnPastAndForeignActorsCannotRunAllocation() throws Exception {
        UUID slot = occupied();
        join(slot, student);
        assertEquals(
                409,
                send("POST", "/slots/" + slot + "/run-allocation", admin, null, null).statusCode());
        assertEquals(
                403,
                send("POST", "/slots/" + slot + "/run-allocation", lecturer, null, null)
                        .statusCode());
        release(slot);
        jdbc.update("update slots set published=false where id=?", slot);
        assertEquals(
                409,
                send("POST", "/slots/" + slot + "/run-allocation", admin, null, null).statusCode());
        jdbc.update("update slots set published=true where id=?", slot);
        clock.current = Instant.parse("2026-10-28T02:00:00Z");
        assertEquals(
                409,
                send("POST", "/slots/" + slot + "/run-allocation", admin, null, null).statusCode());
    }

    @Test
    void eventQueriesAreBoundedPaginatedFilteredAndAdminOnly() throws Exception {
        UUID slot = occupied();
        join(slot, student);
        join(slot, otherStudent);
        release(slot);
        JsonNode run = allocate(slot, 2);
        JsonNode page =
                json(
                        get(
                                "/allocation-events?slotId=" + slot + "&size=1&decision=SKIPPED",
                                admin),
                        200);
        assertEquals(1, page.get("totalElements").asInt());
        UUID event = id(page.get("content").get(0));
        assertEquals(
                id(run).toString(),
                json(get("/allocation-events/" + event, admin), 200).get("runId").asString());
        assertEquals(403, get("/allocation-events/" + event, otherStudent).statusCode());
        assertEquals(400, get("/allocation-events?from=2026-10-01T00:00:00Z", admin).statusCode());
        assertEquals(400, get("/allocation-events?size=101", admin).statusCode());
        assertEquals(404, get("/allocation-events/" + UUID.randomUUID(), admin).statusCode());
    }

    @Test
    void overrideCreatesConfirmedBookingAuditAndIdempotentRetry() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        JsonNode booking = assign(slot, student, "Support request");
        assertEquals("CONFIRMED", booking.get("status").asString());
        assertEquals(id(booking), id(assign(slot, student, "Support request")));
        JsonNode event =
                json(get("/allocation-events?slotId=" + slot, admin), 200).get("content").get(0);
        assertEquals("OVERRIDDEN", event.get("decision").asString());
        assertTrue(event.get("policyId").isNull());
        assertTrue(event.get("computedScore").isNull());
        assertTrue(event.get("randomSeed").isNull());
        assertEquals(admin.getId().toString(), event.get("overriddenBy").asString());
        assertEquals("Support request", event.get("overrideReason").asString());
        assertEquals(
                409,
                send(
                                "POST",
                                "/allocation-runs/" + event.get("runId").asString() + "/replay",
                                admin,
                                null,
                                null)
                        .statusCode());
        assertEquals(1, notificationCount(student, "booking.confirmed"));
        assertTrue(
                json(get("/notifications", student), 200)
                        .get("content")
                        .get(0)
                        .get("body")
                        .asString()
                        .contains("administrator assigned"));
    }

    @Test
    void overrideWithdrawsOutstandingOfferAndInvalidatesOldTab() throws Exception {
        UUID slot = occupied(), old = join(slot, student);
        release(slot);
        offer(slot);
        assign(slot, otherStudent, "Urgent support");
        assertEquals("CANCELLED", waitState(old));
        assertError(reply(old, "accept", student, 1), 409, "WAITLIST_OFFER_CHANGED");
        assertEquals(1, notificationCount(student, "waitlist.expired"));
        UUID delivery =
                jdbc.queryForObject(
                        "select d.id from notification_deliveries d join notifications n on"
                                + " n.id=d.notification_id where n.user_id=? and"
                                + " n.type='waitlist.expired'",
                        UUID.class,
                        student.getId());
        assertNull(
                preparation.prepare(deliveries.findById(delivery).orElseThrow()).getSkipReason());
        assertTrue(
                json(get("/notifications", student), 200)
                        .get("content")
                        .get(0)
                        .get("body")
                        .asString()
                        .contains("withdrawn"));
    }

    @Test
    void failedOverrideRestoresOfferAndDoesNotBypassCurrentConflicts() throws Exception {
        UUID slot = occupied(), old = join(slot, student);
        release(slot);
        offer(slot);
        teaching(otherStudent);
        assertEquals(
                422,
                send(
                                "POST",
                                "/slots/" + slot + "/override",
                                admin,
                                Map.of("studentId", otherStudent.getId(), "reason", "Support"),
                                null)
                        .statusCode());
        assertEquals("OFFERED", waitState(old));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select offer_version from waitlist_entries where id=?", Long.class, old));
        assertEquals(0, notificationCount(student, "waitlist.expired"));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from allocation_events where decision='OVERRIDDEN' and"
                                + " waitlist_entry_id=?",
                        Integer.class,
                        old));
    }

    @Test
    void overrideCannotDisplaceConfirmedBookingAndValidatesReasonAndRole() throws Exception {
        UUID slot = occupied();
        assertEquals(
                409,
                send(
                                "POST",
                                "/slots/" + slot + "/override",
                                admin,
                                Map.of("studentId", student.getId(), "reason", "Support"),
                                null)
                        .statusCode());
        assertEquals(
                403,
                send(
                                "POST",
                                "/slots/" + slot + "/override",
                                lecturer,
                                Map.of("studentId", student.getId(), "reason", "Support"),
                                null)
                        .statusCode());
        assertEquals(
                400,
                send(
                                "POST",
                                "/slots/" + slot + "/override",
                                admin,
                                Map.of("studentId", student.getId(), "reason", " "),
                                null)
                        .statusCode());
        release(slot);
        assign(slot, student, "x".repeat(255));
    }

    @Test
    void overrideConvertsOwnPendingThroughAtomicReplacementAndAudit() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z"), pending = id(create(slot, student));
        JsonNode confirmed = assign(slot, student, "Support");
        assertNotEquals(pending, id(confirmed));
        assertEquals("DECLINED", state(pending));
        assertEquals("CONFIRMED", state(id(confirmed)));
        assertEquals(1, notificationCount(student, "booking.declined"));
    }

    @Test
    void overrideVersusAcceptanceHasExactlyOneWinner() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        offer(slot);
        List<Integer> codes =
                parallel(
                        () -> reply(entry, "accept", student, 1),
                        () ->
                                send(
                                        "POST",
                                        "/slots/" + slot + "/override",
                                        admin,
                                        Map.of(
                                                "studentId",
                                                otherStudent.getId(),
                                                "reason",
                                                "Support"),
                                        null));
        assertEquals(List.of(200, 409), codes);
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=? and status='CONFIRMED'",
                        Integer.class,
                        slot));
    }

    @Test
    void snapshotFailureRollsBackOfferEventsAndOutbox() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        jdbc.execute(
                "create function p10_reject_run() returns trigger language plpgsql as $$ begin"
                        + " raise exception 'fixture'; end $$");
        jdbc.execute(
                "create trigger p10_reject_run before insert on allocation_runs for each row"
                        + " execute function p10_reject_run()");
        try {
            assertEquals(
                    500,
                    send(
                                    "POST",
                                    "/slots/" + slot + "/run-allocation",
                                    admin,
                                    Map.of("seed", 7),
                                    null)
                            .statusCode());
        } finally {
            jdbc.execute("drop trigger p10_reject_run on allocation_runs");
            jdbc.execute("drop function p10_reject_run()");
        }
        assertEquals("WAITING", waitState(entry));
        assertEquals(1, eventCount(entry));
        assertEquals(0, notificationCount(student, "waitlist.offered"));
        allocate(slot, 7);
    }

    @Test
    void overrideAuditFailureRollsBackConfirmedBookingAndRestoresPreviousOffer() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        offer(slot);
        jdbc.execute(
                "create function p10_reject_override() returns trigger language plpgsql as $$ begin"
                    + " if new.decision='OVERRIDDEN' then raise exception 'fixture'; end if; return"
                    + " new; end $$");
        jdbc.execute(
                "create trigger p10_reject_override before insert on allocation_events for each row"
                        + " execute function p10_reject_override()");
        try {
            assertEquals(
                    500,
                    send(
                                    "POST",
                                    "/slots/" + slot + "/override",
                                    admin,
                                    Map.of("studentId", otherStudent.getId(), "reason", "Support"),
                                    null)
                            .statusCode());
        } finally {
            jdbc.execute("drop trigger p10_reject_override on allocation_events");
            jdbc.execute("drop function p10_reject_override()");
        }
        assertEquals("OFFERED", waitState(entry));
        assertEquals(0, notificationCount(otherStudent, "booking.confirmed"));
        assertEquals(0, notificationCount(student, "waitlist.expired"));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=? and status='CONFIRMED'",
                        Integer.class,
                        slot));
    }

    @Test
    void noEligibleBackgroundQueueHasCooldownAndNewJoinWakesIt() throws Exception {
        UUID slot = occupied();
        join(slot, student);
        release(slot);
        teaching(student);
        waitlists.offerNextSystem(slot);
        assertFalse(waitlists.offerCandidates().contains(slot));
        clock.current = NOW.plusSeconds(60);
        assertTrue(waitlists.offerCandidates().contains(slot));
        waitlists.offerNextSystem(slot);
        assertFalse(waitlists.offerCandidates().contains(slot));
        join(slot, otherStudent);
        assertTrue(waitlists.offerCandidates().contains(slot));
        waitlists.offerNextSystem(slot);
        assertEquals(
                "OFFERED",
                json(get("/waitlist/me", otherStudent), 200).get(0).get("status").asString());
    }

    @Test
    void roundRobinCountsConfirmationTimeInsteadOfOldRequestCreationTime() throws Exception {
        activate("ROUND_ROBIN", Map.of());
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        UUID previous = history(otherLecturer, student, "2026-10-29T02:00:00Z", "CONFIRMED");
        jdbc.update(
                "update bookings set created_at=?,confirmed_at=? where id=?",
                java.sql.Timestamp.from(NOW.minus(Duration.ofDays(40))),
                java.sql.Timestamp.from(NOW.minusSeconds(10)),
                previous);
        JsonNode run = allocate(slot, 8);
        assertEquals("NO_ELIGIBLE", run.get("outcome").asString());
        assertEquals(1, run.get("candidateSnapshot").get(0).get("recentAccessCount").asInt());
        assertEquals("WAITING", waitState(entry));
    }

    @Test
    void overrideVersusExpiryDoesNotResurrectWithdrawnOffer() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        JsonNode offered = offer(slot);
        clock.current = Instant.parse(offered.get("offerExpiresAt").asString());
        java.util.concurrent.ExecutorService pool =
                java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var expiry = pool.submit(() -> waitlists.expireDue(entry));
            var assignment =
                    pool.submit(
                            () ->
                                    send(
                                            "POST",
                                            "/slots/" + slot + "/override",
                                            admin,
                                            Map.of(
                                                    "studentId",
                                                    otherStudent.getId(),
                                                    "reason",
                                                    "Support"),
                                            null));
            expiry.get(25, java.util.concurrent.TimeUnit.SECONDS);
            assertEquals(
                    200, assignment.get(25, java.util.concurrent.TimeUnit.SECONDS).statusCode());
        } finally {
            pool.shutdownNow();
        }
        assertTrue(List.of("CANCELLED", "EXPIRED").contains(waitState(entry)));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=? and status='CONFIRMED'",
                        Integer.class,
                        slot));
    }

    @Test
    void roundRobinAllocatorsForDifferentLecturersSerializeSharedStudentAccess() throws Exception {
        activate("ROUND_ROBIN", Map.of());
        UUID first = occupied();
        join(first, student);
        release(first);
        UUID second = slot(otherLecturer, "2026-10-29T02:00:00Z");
        jdbc.update("update slots set status='FULL' where id=?", second);
        join(second, student);
        jdbc.update("update slots set status='OPEN' where id=?", second);
        assertEquals(
                List.of(200, 200),
                parallel(
                        () ->
                                send(
                                        "POST",
                                        "/slots/" + first + "/run-allocation",
                                        admin,
                                        Map.of("seed", 1),
                                        null),
                        () ->
                                send(
                                        "POST",
                                        "/slots/" + second + "/run-allocation",
                                        admin,
                                        Map.of("seed", 1),
                                        null)));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from waitlist_entries where student_id=? and"
                                + " status='OFFERED'",
                        Integer.class,
                        student.getId()));
    }

    @Test
    void fractionalAndOverflowSeedAreRejectedInsteadOfSilentlyCoerced() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        assertEquals(
                400,
                send("POST", "/slots/" + slot + "/run-allocation", admin, Map.of("seed", 1.5), null)
                        .statusCode());
        assertEquals(
                400,
                send(
                                "POST",
                                "/slots/" + slot + "/run-allocation",
                                admin,
                                Map.of("seed", 2147483648L),
                                null)
                        .statusCode());
        assertEquals(
                400,
                send(
                                "POST",
                                "/slots/" + slot + "/run-allocation",
                                admin,
                                Map.of("seed", "123"),
                                null)
                        .statusCode());
    }

    @Test
    void replayRetainsExactScoreAtDatabaseTimestampRoundingBoundary() throws Exception {
        activate("HYBRID", Map.of("needWeight", 0, "waitTimeWeight", 1, "fairnessWeight", 0));
        UUID slot = occupied();
        join(slot, student);
        release(slot);
        clock.current = NOW.plusSeconds(1).plusNanos(999999);
        JsonNode run = allocate(slot, 42);
        assertEquals(0, Instant.parse(run.get("allocatedAt").asString()).getNano() % 1000000);
        assertTrue(
                json(
                                send(
                                        "POST",
                                        "/allocation-runs/" + id(run) + "/replay",
                                        admin,
                                        null,
                                        null),
                                200)
                        .get("matches")
                        .asBoolean());
    }

    private UUID policy(String name) {
        return jdbc.queryForObject(
                "select id from allocation_policies where name=?", UUID.class, name);
    }

    private void activate(String name, Map<String, Object> config) throws Exception {
        json(
                send(
                        "PATCH",
                        "/allocation-policies/" + policy(name),
                        admin,
                        Map.of("config", config),
                        null),
                200);
        json(
                send(
                        "POST",
                        "/allocation-policies/" + policy(name) + "/activate",
                        admin,
                        null,
                        null),
                200);
    }

    private JsonNode allocate(UUID slot, int seed) throws Exception {
        return json(
                send(
                        "POST",
                        "/slots/" + slot + "/run-allocation",
                        admin,
                        Map.of("seed", seed),
                        null),
                200);
    }

    private JsonNode assign(UUID slot, User target, String reason) throws Exception {
        return json(
                send(
                        "POST",
                        "/slots/" + slot + "/override",
                        admin,
                        Map.of("studentId", target.getId(), "reason", reason),
                        null),
                200);
    }

    private UUID history(User faculty, User target, String start, String status) {
        UUID booking = book(slot(faculty, start), target, status);
        jdbc.update(
                "update bookings set created_at=? where id=?",
                java.sql.Timestamp.from(NOW.minusSeconds(86400)),
                booking);
        return booking;
    }

    private UUID occupied() {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        book(slot, winner, "CONFIRMED");
        jdbc.update("update slots set status='FULL' where id=?", slot);
        return slot;
    }

    private void release(UUID slot) throws Exception {
        UUID booking =
                jdbc.queryForObject(
                        "select id from bookings where slot_id=? and status='CONFIRMED'",
                        UUID.class,
                        slot);
        action(booking, "cancel", winner);
    }

    private UUID join(UUID slot, User user) throws Exception {
        return id(json(send("POST", "/slots/" + slot + "/waitlist", user, null, null), 201));
    }

    private JsonNode offer(UUID slot) throws Exception {
        return json(
                send("POST", "/slots/" + slot + "/waitlist/offer-next", lecturer, null, null), 200);
    }

    private HttpResponse<String> reply(UUID entry, String action, User user, long version)
            throws Exception {
        return send(
                "POST",
                "/waitlist/" + entry + "/" + action,
                user,
                Map.of("offerVersion", version),
                null);
    }

    private String waitState(UUID id) {
        return jdbc.queryForObject(
                "select status::text from waitlist_entries where id=?", String.class, id);
    }

    private int eventCount(UUID id) {
        return jdbc.queryForObject(
                "select count(*) from waitlist_events where waitlist_entry_id=?",
                Integer.class,
                id);
    }

    private int notificationCount(User user, String type) {
        return jdbc.queryForObject(
                "select count(*) from notifications where user_id=? and type=?",
                Integer.class,
                user.getId(),
                type);
    }

    private void teaching(User user) {
        jdbc.update(
                "insert into"
                    + " schedule_entries(user_id,semester_id,title,day_of_week,start_time,end_time,source)"
                    + " values (?,?,'Class',3,'09:00','09:30','MANUAL')",
                user.getId(),
                semester.getId());
    }

    private void assertError(HttpResponse<String> response, int status, String error) {
        assertEquals(error, json(response, status).get("error").asString());
    }

    private List<Integer> parallel(
            java.util.concurrent.Callable<HttpResponse<String>> first,
            java.util.concurrent.Callable<HttpResponse<String>> second)
            throws Exception {
        java.util.concurrent.ExecutorService executor =
                java.util.concurrent.Executors.newFixedThreadPool(2);
        java.util.concurrent.CountDownLatch gate = new java.util.concurrent.CountDownLatch(1);
        try {
            var left =
                    executor.submit(
                            () -> {
                                gate.await();
                                return first.call();
                            });
            var right =
                    executor.submit(
                            () -> {
                                gate.await();
                                return second.call();
                            });
            gate.countDown();
            List<Integer> result =
                    new ArrayList<>(
                            List.of(
                                    left.get(25, java.util.concurrent.TimeUnit.SECONDS)
                                            .statusCode(),
                                    right.get(25, java.util.concurrent.TimeUnit.SECONDS)
                                            .statusCode()));
            Collections.sort(result);
            return result;
        } finally {
            executor.shutdownNow();
        }
    }

    private User account(UserRole role, String name) {
        User user =
                users.saveAndFlush(
                        User.builder()
                                .email(UUID.randomUUID() + "@p7.test")
                                .fullName(name)
                                .department("Computer Science")
                                .role(role)
                                .passwordHash("unused")
                                .build());
        accounts.add(user.getId());
        return user;
    }

    private UUID slot(User owner, String start) {
        UUID id = UUID.randomUUID();
        Instant instant = Instant.parse(start);
        jdbc.update(
                "insert into slots(id,lecturer_id,start_at,end_at,meeting_url) values (?,?,?,?,?)",
                id,
                owner.getId(),
                java.sql.Timestamp.from(instant),
                java.sql.Timestamp.from(instant.plusSeconds(1800)),
                "https://private.example/room");
        return id;
    }

    private void busy(User owner, String from, String to) {
        jdbc.update(
                "insert into"
                    + " schedule_entries(user_id,semester_id,title,day_of_week,start_time,end_time,source)"
                    + " values (?,?,'Class',1,?::time,?::time,'MANUAL')",
                owner.getId(),
                semester.getId(),
                from,
                to);
    }

    private UUID book(UUID slot, User owner, String status) {
        UUID id = UUID.randomUUID();
        jdbc.update(
                "insert into bookings(id,slot_id,student_id,semester_id,status) values"
                        + " (?,?,?,?,?::booking_status)",
                id,
                slot,
                owner.getId(),
                semester.getId(),
                status);
        return id;
    }

    private HttpResponse<String> get(String path, User user) throws Exception {
        return send("GET", path, user, null, null);
    }

    private HttpResponse<String> send(
            String method, String path, User user, Object body, String key) throws Exception {
        HttpRequest.Builder request =
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
                        .timeout(Duration.ofSeconds(20));
        if (user != null) {
            JwtClaimsSet claims =
                    JwtClaimsSet.builder()
                            .subject(user.getId().toString())
                            .issuer(properties.getIssuer())
                            .audience(List.of(properties.getAudience()))
                            .issuedAt(Instant.now())
                            .expiresAt(Instant.now().plusSeconds(900))
                            .claim("role", user.getRole().name())
                            .claim("ver", user.getAuthVersion())
                            .build();
            request.header(
                    "Authorization",
                    "Bearer "
                            + encoder.encode(
                                            JwtEncoderParameters.from(
                                                    JwsHeader.with(MacAlgorithm.HS256).build(),
                                                    claims))
                                    .getTokenValue());
        }
        if (key != null) request.header("Idempotency-Key", key);
        request.header("Content-Type", "application/json");
        request.method(
                method,
                body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode create(UUID slot, User user) throws Exception {
        return json(
                send("POST", "/bookings", user, Map.of("slotId", slot, "topic", "Study"), null),
                201);
    }

    private JsonNode action(UUID booking, String action, User user) throws Exception {
        return json(send("POST", "/bookings/" + booking + "/" + action, user, null, null), 200);
    }

    private UUID id(JsonNode value) {
        return UUID.fromString(value.get("id").asString());
    }

    private String state(UUID booking) {
        return jdbc.queryForObject(
                "select status::text from bookings where id=?", String.class, booking);
    }

    private int count(String table, UUID booking) {
        return jdbc.queryForObject(
                "select count(*) from " + table + " where booking_id=?", Integer.class, booking);
    }

    private JsonNode json(HttpResponse<String> response, int expected) {
        assertEquals(expected, response.statusCode(), response.body());
        return mapper.readTree(response.body());
    }
}
