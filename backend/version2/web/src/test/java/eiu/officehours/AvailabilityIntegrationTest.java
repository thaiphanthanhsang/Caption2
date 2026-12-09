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
import java.util.concurrent.*;

@SpringBootTest(
        classes = eiu.officehours.web.OfficeHoursApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.load-dotenv=false")
@ActiveProfiles("test")
@Import(AvailabilityIntegrationTest.FixedTimeConfiguration.class)
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class AvailabilityIntegrationTest {
    // Chủ nhật 07:00 giờ trường. Ngày cố định giúp test không thay kết quả theo ngày chạy.
    static final Instant NOW = Instant.parse("2026-10-25T00:00:00Z");

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedTimeConfiguration {
        @Bean
        @Primary
        Clock availabilityTestClock() {
            return Clock.fixed(NOW, ZoneOffset.UTC);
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
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired SemesterRepository semesters;
    @Autowired JwtEncoder encoder;
    @Autowired JwtProperties properties;
    @Autowired JdbcTemplate jdbc;
    final HttpClient client = HttpClient.newHttpClient();
    final List<UUID> accountIds = new ArrayList<>();
    final List<UUID> semesterIds = new ArrayList<>();
    User admin, student, lecturer, otherLecturer;
    Semester semester;

    @BeforeEach
    void setup() {
        admin = account(UserRole.ADMIN);
        student = account(UserRole.STUDENT);
        lecturer = account(UserRole.LECTURER);
        otherLecturer = account(UserRole.LECTURER);
        semester = term(LocalDate.of(2026, 10, 25), LocalDate.of(2026, 11, 8));
    }

    @AfterEach
    void cleanup() {
        for (UUID id : accountIds) {
            jdbc.update("delete from bookings where lecturer_id=? or student_id=?", id, id);
            jdbc.update("delete from slots where lecturer_id=?", id);
            jdbc.update("delete from availability_rules where lecturer_id=?", id);
            jdbc.update("delete from availability_exceptions where lecturer_id=?", id);
            jdbc.update("delete from schedule_entries where user_id=?", id);
        }
        for (UUID id : semesterIds) {
            jdbc.update("delete from schedule_imports where semester_id=?", id);
            semesters.deleteById(id);
        }
        for (UUID id : accountIds) users.deleteById(id);
    }

    @Test
    void ruleProducesUtcSlotsAndRegenerationKeepsIdsAndPrivateLinks() throws Exception {
        JsonNode rule = createRule(rule());
        assertTrue(rule.get("effectiveTo").isNull());
        assertTrue(rule.get("active").asBoolean());
        assertEquals("https://meet.example/original", rule.get("meetingUrl").asString());
        assertEquals(4, slotCount());
        assertEquals(
                Instant.parse("2026-10-26T02:00:00Z"),
                jdbc.queryForObject(
                                "select min(start_at) from slots where lecturer_id=?",
                                java.sql.Timestamp.class,
                                lecturer.getId())
                        .toInstant());
        assertEquals(
                "09:00",
                jdbc.queryForObject(
                        "select to_char(start_time,'HH24:MI') from availability_rules where id=?",
                        String.class,
                        id(rule)));
        List<UUID> before = slotIds();
        JsonNode regenerate =
                json(send("POST", path("availability-rules/regenerate"), lecturer, null), 200);
        assertEquals(0, regenerate.get("createdCount").asInt());
        assertEquals(0, regenerate.get("updatedCount").asInt());
        assertEquals(before, slotIds());
        JsonNode publicRule =
                json(send("GET", path("availability-rules") + query(), student, null), 200).get(0);
        assertFalse(publicRule.has("meetingUrl"));
        assertTrue(publicRule.get("effectiveTo").isNull());
        assertTrue(
                json(send("GET", path("availability-rules") + query(), admin, null), 200)
                        .get(0)
                        .has("meetingUrl"));
        Map<String, Object> patch = new HashMap<>();
        patch.put("meetingUrl", null);
        patch.put("effectiveTo", null);
        json(send("PATCH", "/availability-rules/" + id(rule), lecturer, patch), 200);
        assertEquals(before, slotIds());
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from slots where lecturer_id=? and meeting_url is not"
                                + " null",
                        Integer.class,
                        lecturer.getId()));
    }

    @Test
    void ownershipValidationAndSemesterDependenciesAreEnforced() throws Exception {
        assertEquals(403, send("POST", path("availability-rules"), student, rule()).statusCode());
        assertEquals(
                403, send("POST", path("availability-rules"), otherLecturer, rule()).statusCode());
        Map<String, Object> invalid = rule();
        invalid.put("endTime", "08:00");
        assertError(
                send("POST", path("availability-rules"), lecturer, invalid),
                422,
                "INVALID_AVAILABILITY_RANGE");
        invalid = rule();
        invalid.put("slotLengthMinutes", 90);
        assertError(
                send("POST", path("availability-rules"), lecturer, invalid),
                422,
                "INVALID_SLOT_LENGTH");
        invalid = rule();
        invalid.put("effectiveFrom", "2026-10-24");
        assertError(
                send("POST", path("availability-rules"), lecturer, invalid),
                422,
                "RULE_OUTSIDE_SEMESTER");
        invalid = rule();
        invalid.put("startTime", "9:00");
        assertEquals(400, send("POST", path("availability-rules"), lecturer, invalid).statusCode());
        for (String url :
                List.of(
                        "http://meet.example",
                        "/relative",
                        "https://name:password@meet.example",
                        "https://bad host")) {
            invalid = rule();
            invalid.put("meetingUrl", url);
            assertError(
                    send("POST", path("availability-rules"), lecturer, invalid),
                    422,
                    "INVALID_MEETING_URL");
        }
        Semester huge = term(LocalDate.of(2026, 1, 1), LocalDate.of(2030, 1, 1));
        invalid = rule();
        invalid.put("semesterId", huge.getId().toString());
        invalid.put("effectiveTo", "2030-01-01");
        assertError(
                send("POST", path("availability-rules"), lecturer, invalid),
                422,
                "AVAILABILITY_LIMIT_EXCEEDED");
        JsonNode saved = createRule(rule());
        assertEquals(
                403,
                send(
                                "PATCH",
                                "/availability-rules/" + id(saved),
                                otherLecturer,
                                Map.of("endTime", "11:00"))
                        .statusCode());
        assertEquals(
                403,
                send("DELETE", "/availability-rules/" + id(saved), student, null).statusCode());
        assertEquals(
                400,
                send(
                                "PATCH",
                                "/availability-rules/" + id(saved),
                                lecturer,
                                Collections.singletonMap("startTime", null))
                        .statusCode());
        assertEquals(
                409, send("DELETE", "/semesters/" + semester.getId(), admin, null).statusCode());
        assertEquals(
                404,
                send("POST", "/lecturers/" + student.getId() + "/availability-rules", admin, rule())
                        .statusCode());
        jdbc.update("update users set is_active=false where id=?", otherLecturer.getId());
        assertEquals(
                403,
                send(
                                "POST",
                                "/lecturers/" + otherLecturer.getId() + "/availability-rules",
                                admin,
                                rule())
                        .statusCode());
    }

    @Test
    void overlappingRuleMutationRollsBackWithoutChangingExistingSlots() throws Exception {
        JsonNode first = createRule(rule());
        List<UUID> before = slotIds();
        Map<String, Object> overlap = rule();
        overlap.put("startTime", "09:15");
        overlap.put("endTime", "09:45");
        overlap.put("slotLengthMinutes", 15);
        assertError(
                send("POST", path("availability-rules"), lecturer, overlap),
                409,
                "AVAILABILITY_OVERLAP");
        assertEquals(before, slotIds());
        assertEquals(1, ruleCount());
        Map<String, Object> adjacent = rule();
        adjacent.put("startTime", "10:00");
        adjacent.put("endTime", "11:00");
        createRule(adjacent);
        assertError(
                send(
                        "PATCH",
                        "/availability-rules/" + id(first),
                        lecturer,
                        Map.of("endTime", "10:30")),
                409,
                "AVAILABILITY_OVERLAP");
        assertEquals(
                "10:00",
                json(send("GET", path("availability-rules") + query(), lecturer, null), 200)
                        .get(0)
                        .get("endTime")
                        .asString());
        assertEquals(8, slotCount());
    }

    @Test
    void blockSubtractsWholeRuleSlotsAndAddCanReopenBlockedTime() throws Exception {
        createRule(rule());
        JsonNode block = createException(exception("BLOCK", "2026-10-26", "09:15", "09:45"));
        assertEquals(2, slotCount());
        JsonNode add = createException(exception("ADD", "2026-10-26", "09:15", "09:45"));
        assertEquals(3, slotCount());
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select capacity from slots where exception_id=?", Integer.class, id(add)));
        assertEquals(
                1800,
                jdbc.queryForObject(
                        "select extract(epoch from end_at-start_at)::int from slots where"
                                + " exception_id=?",
                        Integer.class,
                        id(add)));
        assertEquals(
                409,
                send(
                                "POST",
                                path("availability-exceptions"),
                                lecturer,
                                exception("ADD", "2026-10-26", "09:20", "09:40"))
                        .statusCode());
        // Xóa BLOCK lúc ADD chồng rule phải rollback, không để DB có hai slot chồng nhau.
        assertEquals(
                409,
                send("DELETE", "/availability-exceptions/" + id(block), lecturer, null)
                        .statusCode());
        assertEquals(2, exceptionCount());
        assertEquals(
                204,
                send("DELETE", "/availability-exceptions/" + id(add), lecturer, null).statusCode());
        assertEquals(
                204,
                send("DELETE", "/availability-exceptions/" + id(block), lecturer, null)
                        .statusCode());
        assertEquals(4, slotCount());
        assertEquals(
                422,
                send(
                                "POST",
                                path("availability-exceptions"),
                                lecturer,
                                exception("BLOCK", "2026-12-01", "09:00", "10:00"))
                        .statusCode());
        Map<String, Object> invalid = exception("BLOCK", "2026-10-26", "09:00", "10:00");
        invalid.put("meetingUrl", "https://meet.example");
        assertError(
                send("POST", path("availability-exceptions"), lecturer, invalid),
                422,
                "BLOCK_MEETING_URL_NOT_ALLOWED");
    }

    @Test
    void ruleEditAndDeletePreserveEveryBookingAndWaitlistHistory() throws Exception {
        JsonNode rule = createRule(rule());
        List<UUID> ids = slotIds();
        UUID confirmed = book(ids.get(0), "CONFIRMED");
        book(ids.get(2), "CANCELLED");
        jdbc.update("update slots set capacity=2,status='FULL' where id=?", ids.get(0));
        UUID waitlist = UUID.randomUUID();
        jdbc.update(
                "insert into waitlist_entries(id,slot_id,student_id,status) values"
                        + " (?,?,?,'EXPIRED')",
                waitlist,
                ids.get(1),
                student.getId());
        jdbc.update(
                "insert into"
                    + " allocation_events(waitlist_entry_id,decision,overridden_by,override_reason)"
                    + " values (?,'OVERRIDDEN',?,'test history')",
                waitlist,
                admin.getId());
        json(
                send(
                        "PATCH",
                        "/availability-rules/" + id(rule),
                        lecturer,
                        Map.of("meetingUrl", "https://meet.example/new")),
                200);
        assertEquals(
                "https://meet.example/original",
                jdbc.queryForObject(
                        "select meeting_url from slots where id=?", String.class, ids.get(0)));
        json(
                send(
                        "PATCH",
                        "/availability-rules/" + id(rule),
                        lecturer,
                        Map.of("startTime", "10:00", "endTime", "11:00")),
                200);
        assertEquals(7, slotCount());
        assertFalse(
                jdbc.queryForObject(
                        "select published from slots where id=?", Boolean.class, ids.get(0)));
        assertEquals(
                "FULL",
                jdbc.queryForObject(
                        "select status::text from slots where id=?", String.class, ids.get(0)));
        assertEquals(
                2,
                jdbc.queryForObject(
                        "select capacity from slots where id=?", Integer.class, ids.get(0)));
        assertEquals(
                confirmed,
                jdbc.queryForObject(
                        "select id from bookings where slot_id=?", UUID.class, ids.get(0)));
        assertEquals(
                204,
                send("DELETE", "/availability-rules/" + id(rule), lecturer, null).statusCode());
        assertEquals(3, slotCount());
        assertEquals(0, ruleCount());
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from slots where lecturer_id=? and (rule_id is not null or"
                                + " published=true)",
                        Integer.class,
                        lecturer.getId()));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from allocation_events where waitlist_entry_id=?",
                        Integer.class,
                        waitlist));
    }

    @Test
    void deletingAddPreservesCanceledBookingAndHidesPrivateReason() throws Exception {
        Map<String, Object> payload = exception("ADD", "2026-10-27", "11:00", "12:00");
        payload.put("meetingUrl", "HTTPS://meet.example/extra");
        payload.put("reason", "Private note");
        JsonNode add = createException(payload);
        UUID slot = slotIds().get(0);
        book(slot, "CANCELLED");
        JsonNode other =
                json(send("GET", path("availability-exceptions") + query(), student, null), 200)
                        .get(0);
        assertFalse(other.has("meetingUrl"));
        assertTrue(other.get("reason").isNull());
        assertEquals("Private note", add.get("reason").asString());
        assertEquals("https://meet.example/extra", add.get("meetingUrl").asString());
        assertEquals(
                409, send("DELETE", "/semesters/" + semester.getId(), admin, null).statusCode());
        assertEquals(
                204,
                send("DELETE", "/availability-exceptions/" + id(add), admin, null).statusCode());
        assertEquals(List.of(slot), slotIds());
        assertFalse(
                jdbc.queryForObject("select published from slots where id=?", Boolean.class, slot));
        assertNull(
                jdbc.queryForObject("select exception_id from slots where id=?", UUID.class, slot));
        Map<String, Object> again = exception("ADD", "2026-10-27", "11:00", "12:00");
        again.put("meetingUrl", "https://meet.example/new-link");
        JsonNode replacement = createException(again);
        assertEquals(List.of(slot), slotIds());
        assertTrue(
                jdbc.queryForObject("select published from slots where id=?", Boolean.class, slot));
        assertEquals(
                "https://meet.example/extra",
                jdbc.queryForObject(
                        "select meeting_url from slots where id=?", String.class, slot));
        assertEquals(
                204,
                send("DELETE", "/availability-exceptions/" + id(replacement), lecturer, null)
                        .statusCode());
        assertFalse(
                jdbc.queryForObject("select published from slots where id=?", Boolean.class, slot));
    }

    @Test
    void blockAndTeachingCannotInvalidatePendingOrConfirmedAppointments() throws Exception {
        createRule(rule());
        UUID booking = book(slotIds().get(0), "PENDING");
        assertError(
                send(
                        "POST",
                        path("availability-exceptions"),
                        lecturer,
                        exception("BLOCK", "2026-10-26", "09:00", "09:30")),
                422,
                "AVAILABILITY_HAS_BOOKINGS");
        assertEquals(0, exceptionCount());
        assertEquals(
                422,
                send("POST", "/users/me/schedule-entries", lecturer, manual("09:00", "09:30"))
                        .statusCode());
        assertEquals(
                422,
                send("POST", "/users/me/schedule-entries/batch", lecturer, batch("09:00", "09:30"))
                        .statusCode());
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from schedule_imports where semester_id=?",
                        Integer.class,
                        semester.getId()));
        jdbc.update("update bookings set status='CONFIRMED' where id=?", booking);
        assertEquals(
                422,
                send(
                                "POST",
                                path("availability-exceptions"),
                                lecturer,
                                exception("BLOCK", "2026-10-26", "09:00", "09:30"))
                        .statusCode());
        createException(exception("BLOCK", "2026-10-26", "09:30", "10:00"));
        assertEquals(3, slotCount());
    }

    @Test
    void timetableCrudImportAndClearRegenerateAvailabilityAtomically() throws Exception {
        createRule(rule());
        JsonNode busy =
                json(
                        send(
                                "POST",
                                "/users/me/schedule-entries",
                                lecturer,
                                manual("09:00", "09:30")),
                        201);
        assertEquals(2, slotCount());
        json(
                send(
                        "PATCH",
                        "/schedule-entries/" + id(busy),
                        lecturer,
                        Map.of("startTime", "09:30", "endTime", "10:00")),
                200);
        assertEquals(2, slotCount());
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from slots where lecturer_id=? and (start_at at time zone"
                                + " 'Asia/Ho_Chi_Minh')::time='09:30'",
                        Integer.class,
                        lecturer.getId()));
        assertEquals(
                204, send("DELETE", "/schedule-entries/" + id(busy), lecturer, null).statusCode());
        assertEquals(4, slotCount());
        json(
                send("POST", "/users/me/schedule-entries/batch", lecturer, batch("09:00", "10:00")),
                201);
        assertEquals(0, slotCount());
        json(
                send(
                        "DELETE",
                        "/users/me/schedule-entries/imported?semesterId=" + semester.getId(),
                        lecturer,
                        null),
                200);
        assertEquals(4, slotCount());
        JsonNode add = createException(exception("ADD", "2026-10-27", "11:00", "12:00"));
        Map<String, Object> tuesday = manual("11:15", "11:30");
        tuesday.put("dayOfWeek", 2);
        JsonNode block = json(send("POST", "/users/me/schedule-entries", lecturer, tuesday), 201);
        assertEquals(4, slotCount());
        assertEquals(
                422,
                send(
                                "POST",
                                path("availability-exceptions"),
                                lecturer,
                                exception("ADD", "2026-10-27", "11:00", "12:00"))
                        .statusCode());
        assertEquals(
                204, send("DELETE", "/schedule-entries/" + id(block), lecturer, null).statusCode());
        assertEquals(5, slotCount());
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from slots where exception_id=?", Integer.class, id(add)));
        assertEquals(
                409,
                send(
                                "POST",
                                path("availability-exceptions"),
                                lecturer,
                                exception("ADD", "2026-10-26", "09:00", "10:00"))
                        .statusCode());
    }

    @Test
    void concurrentRuleAndTimetableWritesProduceOneConsistentSchedule() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            var first =
                    pool.submit(
                            () -> {
                                start.await();
                                return send("POST", path("availability-rules"), lecturer, rule())
                                        .statusCode();
                            });
            var second =
                    pool.submit(
                            () -> {
                                start.await();
                                return send(
                                                "POST",
                                                "/users/me/schedule-entries",
                                                lecturer,
                                                manual("09:00", "09:30"))
                                        .statusCode();
                            });
            start.countDown();
            assertEquals(201, first.get(15, TimeUnit.SECONDS));
            assertEquals(201, second.get(15, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(2, slotCount());
        assertEquals(
                "09:30",
                jdbc.queryForObject(
                        "select min(to_char(start_at at time zone 'Asia/Ho_Chi_Minh','HH24:MI'))"
                                + " from slots where lecturer_id=?",
                        String.class,
                        lecturer.getId()));
    }

    @Test
    void concurrentOverlappingDefinitionsCannotBothCommit() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            Callable<Integer> create =
                    () -> {
                        start.await();
                        return send("POST", path("availability-rules"), lecturer, rule())
                                .statusCode();
                    };
            var first = pool.submit(create);
            var second = pool.submit(create);
            start.countDown();
            Set<Integer> statuses =
                    Set.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
            assertEquals(Set.of(201, 409), statuses);
        } finally {
            pool.shutdownNow();
        }
        assertEquals(1, ruleCount());
        assertEquals(4, slotCount());
    }

    @Test
    void pastAndOngoingSlotsRemainFixedAndDoNotCauseExclusionFailures() throws Exception {
        UUID ongoing = UUID.randomUUID(), past = UUID.randomUUID();
        jdbc.update(
                "insert into slots(id,lecturer_id,start_at,end_at) values (?,?,?,?)",
                ongoing,
                lecturer.getId(),
                java.sql.Timestamp.from(NOW.minusSeconds(1800)),
                java.sql.Timestamp.from(NOW.plusSeconds(5400)));
        jdbc.update(
                "insert into slots(id,lecturer_id,start_at,end_at) values (?,?,?,?)",
                past,
                lecturer.getId(),
                java.sql.Timestamp.from(NOW.minusSeconds(86400)),
                java.sql.Timestamp.from(NOW.minusSeconds(82800)));
        Map<String, Object> sunday = rule();
        sunday.put("dayOfWeek", 7);
        sunday.put("startTime", "07:00");
        sunday.put("endTime", "09:00");
        createRule(sunday);
        assertEquals(11, slotCount());
        assertTrue(slotIds().containsAll(List.of(ongoing, past)));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from slots where lecturer_id=? and start_at>? and"
                                + " start_at<(?::timestamptz + interval '1 day')",
                        Integer.class,
                        lecturer.getId(),
                        java.sql.Timestamp.from(NOW),
                        java.sql.Timestamp.from(NOW)));
    }

    @Test
    void blockSpanningPastAndFutureIgnoresAnAlreadyFinishedBooking() throws Exception {
        UUID past = UUID.randomUUID();
        jdbc.update(
                "insert into slots(id,lecturer_id,start_at,end_at) values (?,?,?,?)",
                past,
                lecturer.getId(),
                java.sql.Timestamp.from(NOW.minusSeconds(3600)),
                java.sql.Timestamp.from(NOW.minusSeconds(1800)));
        book(past, "CONFIRMED");
        createException(exception("BLOCK", "2026-10-25", "06:00", "08:00"));
        assertEquals(List.of(past), slotIds());
    }

    private Map<String, Object> rule() {
        Map<String, Object> value = new HashMap<>();
        value.put("semesterId", semester.getId().toString());
        value.put("dayOfWeek", 1);
        value.put("startTime", "09:00");
        value.put("endTime", "10:00");
        value.put("slotLengthMinutes", 30);
        value.put("effectiveFrom", "2026-10-25");
        value.put("effectiveTo", null);
        value.put("meetingUrl", "https://meet.example/original");
        return value;
    }

    private Map<String, Object> exception(String type, String date, String start, String end) {
        Map<String, Object> value = new HashMap<>();
        value.put("semesterId", semester.getId().toString());
        value.put("type", type);
        value.put("date", date);
        value.put("startTime", start);
        value.put("endTime", end);
        return value;
    }

    private Map<String, Object> manual(String start, String end) {
        Map<String, Object> value = new HashMap<>();
        value.put("semesterId", semester.getId().toString());
        value.put("title", "Teaching");
        value.put("dayOfWeek", 1);
        value.put("startTime", start);
        value.put("endTime", end);
        return value;
    }

    private Map<String, Object> batch(String start, String end) {
        Map<String, Object> row = new HashMap<>();
        row.put("day", "Thứ 2");
        row.put("date", null);
        row.put("startTime", start);
        row.put("endTime", end);
        row.put("subjectCode", "TEST");
        row.put("subjectName", "Teaching");
        row.put("group", "");
        row.put("room", "");
        row.put("lecturerName", "");
        return Map.of(
                "semesterId",
                semester.getId().toString(),
                "mode",
                "REPLACE",
                "sourceFiles",
                List.of("test.pdf"),
                "rows",
                List.of(row));
    }

    private JsonNode createRule(Map<String, Object> body) throws Exception {
        return json(send("POST", path("availability-rules"), lecturer, body), 201);
    }

    private JsonNode createException(Map<String, Object> body) throws Exception {
        return json(send("POST", path("availability-exceptions"), lecturer, body), 201);
    }

    private String path(String suffix) {
        return "/lecturers/" + lecturer.getId() + "/" + suffix;
    }

    private String query() {
        return "?semesterId=" + semester.getId();
    }

    private UUID id(JsonNode node) {
        return UUID.fromString(node.get("id").asString());
    }

    private int slotCount() {
        return jdbc.queryForObject(
                "select count(*) from slots where lecturer_id=?", Integer.class, lecturer.getId());
    }

    private int ruleCount() {
        return jdbc.queryForObject(
                "select count(*) from availability_rules where lecturer_id=?",
                Integer.class,
                lecturer.getId());
    }

    private int exceptionCount() {
        return jdbc.queryForObject(
                "select count(*) from availability_exceptions where lecturer_id=?",
                Integer.class,
                lecturer.getId());
    }

    private List<UUID> slotIds() {
        return jdbc.queryForList(
                "select id from slots where lecturer_id=? order by start_at,id",
                UUID.class,
                lecturer.getId());
    }

    private UUID book(UUID slot, String status) {
        UUID id = UUID.randomUUID();
        jdbc.update(
                "insert into bookings(id,slot_id,student_id,semester_id,status) values"
                        + " (?,?,?,?,?::booking_status)",
                id,
                slot,
                student.getId(),
                semester.getId(),
                status);
        return id;
    }

    private User account(UserRole role) {
        User user =
                users.saveAndFlush(
                        User.builder()
                                .email(UUID.randomUUID() + "@p5.test")
                                .fullName("P5 " + role)
                                .role(role)
                                .passwordHash("not-used")
                                .build());
        accountIds.add(user.getId());
        return user;
    }

    private Semester term(LocalDate start, LocalDate end) {
        Semester value =
                semesters.saveAndFlush(
                        Semester.builder().name("P5 test").startDate(start).endDate(end).build());
        semesterIds.add(value.getId());
        return value;
    }

    private HttpResponse<String> send(String method, String path, User user, Object body)
            throws Exception {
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
        String token =
                encoder.encode(
                                JwtEncoderParameters.from(
                                        JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                        .getTokenValue();
        HttpRequest request =
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
                        .header("Authorization", "Bearer " + token)
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(20))
                        .method(
                                method,
                                body == null
                                        ? HttpRequest.BodyPublishers.noBody()
                                        : HttpRequest.BodyPublishers.ofString(
                                                mapper.writeValueAsString(body)))
                        .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> response, int status) {
        assertEquals(status, response.statusCode(), response.body());
        return mapper.readTree(response.body());
    }

    private void assertError(HttpResponse<String> response, int status, String error) {
        assertEquals(error, json(response, status).get("error").asString());
    }
}
