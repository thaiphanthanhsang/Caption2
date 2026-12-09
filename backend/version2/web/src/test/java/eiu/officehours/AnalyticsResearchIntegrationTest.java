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
@Import(AnalyticsResearchIntegrationTest.FixedTimeConfiguration.class)
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class AnalyticsResearchIntegrationTest {
    static final Instant NOW = Instant.parse("2026-10-26T00:00:00Z");

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedTimeConfiguration {
        @Bean
        @Primary
        TestClock groupTestClock() {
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

    @Autowired
    eiu.officehours.application.service.NotificationDeliveryPreparationService preparation;

    @Autowired NotificationDeliveryRepository deliveries;

    final List<UUID> demandIds = new ArrayList<>(), experimentIds = new ArrayList<>();

    @BeforeEach
    void setup() {
        clock.current = NOW;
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
        for (UUID id : experimentIds) jdbc.update("delete from experiment_groups where id=?", id);
        for (UUID id : demandIds) jdbc.update("delete from synthetic_demand_runs where id=?", id);
        experimentIds.clear();
        demandIds.clear();
        jdbc.update("update allocation_policies set config='{}',is_active=false");
        jdbc.update("update allocation_policies set is_active=true where name='FCFS'");
        for (UUID id : accounts)
            jdbc.update("delete from bookings where student_id=? or lecturer_id=?", id, id);
        for (UUID id : accounts) jdbc.update("delete from slots where lecturer_id=?", id);
        for (UUID id : accounts) {
            jdbc.update("delete from availability_rules where lecturer_id=?", id);
            jdbc.update("delete from availability_exceptions where lecturer_id=?", id);
        }
        for (UUID id : accounts)
            jdbc.update(
                    "delete from recurring_bookings where student_id=? or lecturer_id=?", id, id);
        for (UUID id : terms) semesters.deleteById(id);
        for (UUID id : accounts) users.deleteById(id);
        accounts.clear();
        terms.clear();
    }

    private static final String RANGE = "?from=2026-10-01&to=2026-12-31";

    @Test
    void advisorLoadAndNoShowUseActualStatusesAndGroupAccesses() throws Exception {
        UUID completed = book(slot(lecturer, "2026-10-23T02:00:00Z"), student, "COMPLETED");
        book(slot(lecturer, "2026-10-24T02:00:00Z"), otherStudent, "NO_SHOW");
        book(slot(lecturer, "2026-10-28T02:00:00Z"), student, "PENDING");
        jdbc.update(
                "insert into booking_participants(booking_id,student_id) values (?,?)",
                completed,
                otherStudent.getId());
        JsonNode loads = json(get("/admin/analytics/advisor-load" + RANGE, admin), 200);
        JsonNode row = null;
        for (JsonNode item : loads)
            if (item.get("lecturerId").asString().equals(lecturer.getId().toString())) row = item;
        assertNotNull(row);
        assertEquals(3, row.get("bookings").asInt());
        assertEquals(1, row.get("hours").asDouble());
        assertEquals(3, row.get("studentAccesses").asInt());
        JsonNode noShow = json(get("/admin/analytics/no-show-rate" + RANGE, admin), 200);
        assertEquals(50, noShow.get("ratePct").asDouble());
        assertEquals(1, noShow.get("completed").asInt());
        assertEquals(1, noShow.get("noShow").asInt());
        assertEquals(403, get("/admin/analytics/equity" + RANGE, student).statusCode());
        assertEquals(400, get("/admin/analytics/equity?from=2026-10-01", admin).statusCode());
    }

    @Test
    void equityIncludesZeroAndInactiveStudentsAndDeduplicatesOwnerParticipant() throws Exception {
        book(slot(lecturer, "2026-10-23T02:00:00Z"), student, "COMPLETED");
        jdbc.update("update users set is_active=false where id=?", otherStudent.getId());
        JsonNode result = json(get("/admin/analytics/equity" + RANGE, admin), 200);
        assertEquals(2, result.get("populationSize").asInt());
        assertEquals(.5, result.get("giniSlotsPerStudent").asDouble());
        assertEquals(50, result.get("pctStudentsWithSlot").asDouble());
        UUID second = book(slot(lecturer, "2026-10-24T02:00:00Z"), otherStudent, "COMPLETED");
        jdbc.update(
                "insert into booking_participants(booking_id,student_id) values (?,?)",
                second,
                otherStudent.getId());
        result = json(get("/admin/analytics/equity" + RANGE, admin), 200);
        assertEquals(2, result.get("grantCount").asInt());
        assertEquals(0, result.get("giniSlotsPerStudent").asDouble());
    }

    @Test
    void overrideExcludedFromEquityByDefaultButOperationalLoadIncludesIt() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        json(
                send(
                        "POST",
                        "/slots/" + slot + "/override",
                        admin,
                        Map.of("studentId", student.getId(), "reason", "Support"),
                        null),
                200);
        assertEquals(
                0,
                json(get("/admin/analytics/equity" + RANGE, admin), 200).get("grantCount").asInt());
        assertEquals(
                1,
                json(get("/admin/analytics/equity" + RANGE + "&includeOverrides=true", admin), 200)
                        .get("grantCount")
                        .asInt());
        JsonNode summary = json(get("/users/me/dashboard-summary", student), 200);
        assertEquals(1, summary.get("confirmedBookings").asInt());
        assertEquals(0, summary.get("activeUsers").asInt());
        assertEquals(
                5, json(get("/users/me/dashboard-summary", admin), 200).get("activeUsers").asInt());
    }

    @Test
    void dashboardCountsGroupMembershipWithoutShowingOtherUsersPrivateBookings() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        jdbc.update("update slots set capacity=2 where id=?", slot);
        json(
                send(
                        "POST",
                        "/bookings/group",
                        student,
                        Map.of(
                                "slotId",
                                slot,
                                "participantEmails",
                                List.of(otherStudent.getEmail())),
                        null),
                201);
        assertEquals(
                1,
                json(get("/users/me/dashboard-summary", otherStudent), 200)
                        .get("pendingBookings")
                        .asInt());
        assertEquals(
                1,
                json(get("/users/me/dashboard-summary", lecturer), 200)
                        .get("pendingBookings")
                        .asInt());
    }

    @Test
    void policyComparisonUsesVersionedOfferTransitionsAndUniqueSlotOpportunity() throws Exception {
        User winner = account(UserRole.STUDENT, "Winner");
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z"), old = book(slot, winner, "CONFIRMED");
        jdbc.update("update slots set status='FULL' where id=?", slot);
        UUID entry =
                id(json(send("POST", "/slots/" + slot + "/waitlist", student, null, null), 201));
        action(old, "cancel", winner);
        json(
                send("POST", "/slots/" + slot + "/run-allocation", admin, Map.of("seed", 1), null),
                200);
        json(
                send(
                        "POST",
                        "/waitlist/" + entry + "/decline",
                        student,
                        Map.of("offerVersion", 1),
                        null),
                200);
        jdbc.update("update slots set status='FULL' where id=?", slot);
        json(send("POST", "/slots/" + slot + "/waitlist", student, null, null), 201);
        jdbc.update("update slots set status='OPEN' where id=?", slot);
        json(
                send("POST", "/slots/" + slot + "/run-allocation", admin, Map.of("seed", 2), null),
                200);
        json(
                send(
                        "POST",
                        "/waitlist/" + entry + "/accept",
                        student,
                        Map.of("offerVersion", 2),
                        null),
                200);
        JsonNode result = json(get("/admin/analytics/policy-comparison" + RANGE, admin), 200),
                fcfs = null;
        for (JsonNode row : result) if (row.get("policyName").asString().equals("FCFS")) fcfs = row;
        assertNotNull(fcfs);
        assertEquals(2, fcfs.get("offers").asInt());
        assertEquals(1, fcfs.get("accepted").asInt());
        assertEquals(1, fcfs.get("rejected").asInt());
        assertEquals(1, fcfs.get("slots").asInt());
        assertEquals(100, fcfs.get("utilizationPct").asDouble());
    }

    @Test
    void generatedDatasetUsesRequestedPopulationAndStableCanonicalHash() throws Exception {
        JsonNode first = demand(42, "UNIFORM"), second = demand(42, "UNIFORM");
        assertEquals(first.get("datasetHash").asString(), second.get("datasetHash").asString());
        assertEquals(24, first.get("numStudents").asInt());
        assertEquals(24, first.get("eventCount").asInt());
        JsonNode dataset = json(get("/research/synthetic-demand/" + id(first), admin), 200);
        assertEquals(24, dataset.get("students").size());
        assertEquals(24, dataset.get("slots").size());
        int candidates = 0;
        for (JsonNode slot : dataset.get("slots")) candidates += slot.get("candidates").size();
        assertEquals(candidates, first.get("candidateCount").asInt());
        assertEquals(5, jdbc.queryForObject("select count(*) from users", Integer.class));
        assertNotEquals(
                first.get("datasetHash").asString(),
                demand(43, "UNIFORM").get("datasetHash").asString());
    }

    @Test
    void seedAndPopulationValidationDoNotSilentlyCoerceOrShrink() throws Exception {
        Map<String, Object> request = new HashMap<>(demandBody(42, "UNIFORM"));
        request.put("numStudents", 2.5);
        assertEquals(
                400, send("POST", "/research/synthetic-demand", admin, request, null).statusCode());
        request.put("numStudents", 1000);
        request.put("numLecturers", 100);
        assertEquals(
                422, send("POST", "/research/synthetic-demand", admin, request, null).statusCode());
        request.put("seed", 1.1);
        assertEquals(
                400, send("POST", "/research/synthetic-demand", admin, request, null).statusCode());
        assertEquals(
                403,
                send("POST", "/research/synthetic-demand", student, demandBody(1, "POISSON"), null)
                        .statusCode());
    }

    @Test
    void allFourPoliciesPersistOrderedResultsAndReplaySavedConfigAfterChange() throws Exception {
        JsonNode demand = demand(77, "POISSON"),
                group =
                        experiment(
                                id(demand), List.of("HYBRID", "ROUND_ROBIN", "NEED", "FCFS"), 1234);
        assertEquals(4, group.get("results").size());
        assertEquals("HYBRID", group.get("results").get(0).get("policyName").asString());
        for (JsonNode result : group.get("results")) {
            assertEquals(24, result.get("metrics").get("populationSize").asInt());
            assertEquals(24, result.get("metrics").get("slotCount").asInt());
            assertTrue(result.get("metrics").get("giniSlotsPerStudent").asDouble() >= 0);
        }
        UUID need =
                jdbc.queryForObject(
                        "select id from allocation_policies where name='NEED'", UUID.class);
        json(
                send(
                        "PATCH",
                        "/allocation-policies/" + need,
                        admin,
                        Map.of("config", Map.of("needWeight", 0, "waitTimeWeight", 1)),
                        null),
                200);
        clock.current = NOW.plus(Duration.ofDays(10));
        assertTrue(
                json(
                                send(
                                        "POST",
                                        "/research/experiments/" + id(group) + "/replay",
                                        admin,
                                        null,
                                        null),
                                200)
                        .get("matches")
                        .asBoolean());
        assertEquals(
                1,
                json(get("/research/experiments?size=1", admin), 200).get("totalElements").asInt());
    }

    @Test
    void exportHasActualDatasetRawOutcomesAndValidCsv() throws Exception {
        JsonNode group =
                experiment(id(demand(9, "BURST_BEFORE_DEADLINE")), List.of("FCFS", "HYBRID"), 2);
        JsonNode exported =
                json(get("/research/experiments/" + id(group) + "/export?format=json", admin), 200);
        assertEquals(24, exported.get("demand").get("students").size());
        assertEquals(2, exported.get("rawResults").size());
        for (JsonNode result : exported.get("rawResults")) {
            int filled = 0;
            for (JsonNode event : result.get("events"))
                if (!event.get("studentId").isNull()) filled++;
            assertEquals(filled, result.get("metrics").get("filledSlots").asInt());
        }
        HttpResponse<String> csv =
                get("/research/experiments/" + id(group) + "/export?format=csv", admin);
        assertEquals(200, csv.statusCode());
        assertTrue(csv.body().startsWith("experimentId,policy,slotId"));
        assertTrue(csv.headers().firstValue("Content-Disposition").orElse("").contains(".csv"));
        assertEquals(
                403, get("/research/experiments/" + id(group) + "/export", student).statusCode());
    }

    @Test
    void snapshotsAreImmutableAndFailedSecondPolicyLeavesNoPartialExperiment() throws Exception {
        JsonNode demand = demand(7, "UNIFORM");
        jdbc.execute(
                "create function p12_fail_result() returns trigger language plpgsql as $$ begin if"
                    + " new.policy_order=1 then raise exception 'fixture'; end if; return new; end"
                    + " $$");
        jdbc.execute(
                "create trigger p12_fail_result before insert on experiments for each row execute"
                        + " function p12_fail_result()");
        try {
            assertEquals(
                    500,
                    send(
                                    "POST",
                                    "/research/experiments",
                                    admin,
                                    Map.of(
                                            "demandRunId",
                                            id(demand),
                                            "policyNames",
                                            List.of("FCFS", "NEED"),
                                            "seed",
                                            1),
                                    null)
                            .statusCode());
        } finally {
            jdbc.execute("drop trigger p12_fail_result on experiments");
            jdbc.execute("drop function p12_fail_result()");
        }
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from experiment_groups where demand_run_id=?",
                        Integer.class,
                        id(demand)));
        JsonNode group = experiment(id(demand), List.of("FCFS", "NEED"), 1);
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () ->
                        jdbc.update(
                                "update synthetic_demand_runs set dataset='{}' where id=?",
                                id(demand)));
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () -> jdbc.update("update experiment_groups set seed=2 where id=?", id(group)));
        assertThrows(
                org.springframework.dao.DataAccessException.class,
                () ->
                        jdbc.update(
                                "update experiments set result_snapshot='{}' where"
                                        + " experiment_group_id=?",
                                id(group)));
    }

    @Test
    void experimentValidationAndMissingDataHaveStableFailures() throws Exception {
        JsonNode demand = demand(1, "UNIFORM");
        assertEquals(
                400,
                send(
                                "POST",
                                "/research/experiments",
                                admin,
                                Map.of(
                                        "demandRunId",
                                        id(demand),
                                        "policyNames",
                                        List.of("FCFS", "FCFS"),
                                        "seed",
                                        1),
                                null)
                        .statusCode());
        assertEquals(
                404, get("/research/synthetic-demand/" + UUID.randomUUID(), admin).statusCode());
        assertEquals(404, get("/research/experiments/" + UUID.randomUUID(), admin).statusCode());
        assertEquals(400, get("/research/experiments?size=101", admin).statusCode());
    }

    private Map<String, Object> demandBody(int seed, String pattern) {
        return Map.of(
                "seed",
                seed,
                "popularitySkew",
                1.2,
                "arrivalPattern",
                pattern,
                "numStudents",
                24,
                "numLecturers",
                3);
    }

    private JsonNode demand(int seed, String pattern) throws Exception {
        JsonNode result =
                json(
                        send(
                                "POST",
                                "/research/synthetic-demand",
                                admin,
                                demandBody(seed, pattern),
                                null),
                        201);
        demandIds.add(id(result));
        return result;
    }

    private JsonNode experiment(UUID demand, List<String> names, int seed) throws Exception {
        JsonNode result =
                json(
                        send(
                                "POST",
                                "/research/experiments",
                                admin,
                                Map.of("demandRunId", demand, "policyNames", names, "seed", seed),
                                null),
                        201);
        experimentIds.add(id(result));
        return result;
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
