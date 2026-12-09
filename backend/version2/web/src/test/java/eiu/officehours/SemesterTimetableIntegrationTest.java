package eiu.officehours;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.settings.JwtProperties;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.model.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.*;

import tools.jackson.databind.*;

import java.io.ByteArrayInputStream;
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
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class SemesterTimetableIntegrationTest {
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
    User admin, student, lecturer;
    Semester semester;
    UUID previousActive;

    @BeforeEach
    void setup() {
        previousActive = semesters.findByIsActiveTrue().map(Semester::getId).orElse(null);
        admin = account(UserRole.ADMIN);
        student = account(UserRole.STUDENT);
        lecturer = account(UserRole.LECTURER);
        semester =
                semesters.saveAndFlush(
                        Semester.builder()
                                .name("P4 test")
                                .startDate(LocalDate.of(2026, 8, 1))
                                .endDate(LocalDate.of(2026, 12, 31))
                                .build());
        semesterIds.add(semester.getId());
    }

    @AfterEach
    void cleanup() {
        for (UUID id : accountIds) {
            jdbc.update("delete from bookings where student_id=? or lecturer_id=?", id, id);
            jdbc.update("delete from slots where lecturer_id=?", id);
            jdbc.update("delete from schedule_entries where user_id=?", id);
        }
        for (UUID id : semesterIds) {
            jdbc.update("delete from schedule_imports where semester_id=?", id);
            semesters.deleteById(id);
        }
        for (UUID id : accountIds) users.deleteById(id);
        if (previousActive != null) {
            jdbc.update("update semesters set is_active=false where is_active=true");
            jdbc.update("update semesters set is_active=true where id=?", previousActive);
        }
    }

    @Test
    void semesterCrudActivationAndDependentDataGuards() throws Exception {
        assertEquals(
                403,
                send(
                                "POST",
                                "/semesters",
                                student,
                                Map.of(
                                        "name",
                                        "Invalid",
                                        "startDate",
                                        "2026-01-01",
                                        "endDate",
                                        "2026-12-31"))
                        .statusCode());
        assertEquals(
                422,
                send(
                                "PATCH",
                                "/semesters/" + semester.getId(),
                                admin,
                                Map.of("endDate", "2026-07-01"))
                        .statusCode());
        JsonNode created =
                json(
                        send(
                                "POST",
                                "/semesters",
                                admin,
                                Map.of(
                                        "name",
                                        "Next",
                                        "startDate",
                                        "2027-01-01",
                                        "endDate",
                                        "2027-05-31")),
                        201);
        UUID next = UUID.fromString(created.get("id").asString());
        semesterIds.add(next);
        assertFalse(created.get("active").asBoolean());
        json(send("POST", "/semesters/" + semester.getId() + "/activate", admin, null), 200);
        assertEquals(
                semester.getId().toString(),
                json(send("GET", "/semesters/active", student, null), 200).get("id").asString());
        assertEquals(0, json(send("GET", "/users/me/schedule-entries", student, null), 200).size());
        User otherAdmin = account(UserRole.ADMIN);
        var pool = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            var first =
                    pool.submit(
                            () -> {
                                start.await();
                                return send("POST", "/semesters/" + next + "/activate", admin, null)
                                        .statusCode();
                            });
            var second =
                    pool.submit(
                            () -> {
                                start.await();
                                return send(
                                                "POST",
                                                "/semesters/" + semester.getId() + "/activate",
                                                otherAdmin,
                                                null)
                                        .statusCode();
                            });
            start.countDown();
            assertEquals(200, first.get(15, TimeUnit.SECONDS));
            assertEquals(200, second.get(15, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from semesters where is_active=true", Integer.class));
        json(
                send(
                        "POST",
                        "/users/me/schedule-entries",
                        student,
                        manual("Busy", 1, "09:00", "10:00")),
                201);
        assertEquals(
                409, send("DELETE", "/semesters/" + semester.getId(), admin, null).statusCode());
        assertEquals(
                409,
                send(
                                "PATCH",
                                "/semesters/" + semester.getId(),
                                admin,
                                Map.of("startDate", "2026-08-02"))
                        .statusCode());
        assertEquals(
                "Renamed",
                json(
                                send(
                                        "PATCH",
                                        "/semesters/" + semester.getId(),
                                        admin,
                                        Map.of("name", "Renamed")),
                                200)
                        .get("name")
                        .asString());
        assertEquals(204, send("DELETE", "/semesters/" + next, admin, null).statusCode());
        semesterIds.remove(next);
        assertTrue(json(send("GET", "/semesters", lecturer, null), 200).isArray());
    }

    @Test
    void manualCrudHonorsOwnershipNullPatchAndDuplicateKey() throws Exception {
        JsonNode entry =
                json(
                        send(
                                "POST",
                                "/users/me/schedule-entries",
                                student,
                                manual("Busy", 7, "09:00", "10:00")),
                        201);
        String id = entry.get("id").asString();
        assertEquals("MANUAL", entry.get("source").asString());
        assertEquals("09:00", entry.get("startTime").asString());
        assertEquals(
                "09:00",
                jdbc.queryForObject(
                        "select to_char(start_time, 'HH24:MI') from schedule_entries where id=?",
                        String.class,
                        UUID.fromString(id)));
        assertEquals(
                403,
                send(
                                "GET",
                                "/users/"
                                        + student.getId()
                                        + "/schedule-entries?semesterId="
                                        + semester.getId(),
                                lecturer,
                                null)
                        .statusCode());
        assertEquals(
                403,
                send("PATCH", "/schedule-entries/" + id, lecturer, Map.of("title", "Hacked"))
                        .statusCode());
        assertEquals(403, send("DELETE", "/schedule-entries/" + id, lecturer, null).statusCode());
        assertEquals(
                403,
                send(
                                "POST",
                                "/users/" + lecturer.getId() + "/schedule-entries",
                                student,
                                manual("Hacked", 1, "09:00", "10:00"))
                        .statusCode());
        assertEquals(
                409,
                send(
                                "POST",
                                "/users/me/schedule-entries",
                                student,
                                manual("Same key", 7, "09:00", "10:00"))
                        .statusCode());
        assertEquals(
                422,
                send("PATCH", "/schedule-entries/" + id, student, Map.of("endTime", "08:00"))
                        .statusCode());
        assertEquals(
                400,
                send(
                                "PATCH",
                                "/schedule-entries/" + id,
                                student,
                                Collections.singletonMap("title", null))
                        .statusCode());
        Map<String, Object> patch = new HashMap<>();
        patch.put("room", null);
        patch.put("notes", "Updated");
        JsonNode updated = json(send("PATCH", "/schedule-entries/" + id, student, patch), 200);
        assertFalse(updated.has("room"));
        assertEquals("Updated", updated.get("notes").asString());
        assertEquals(204, send("DELETE", "/schedule-entries/" + id, admin, null).statusCode());
        assertEquals(0, countEntries(student));
    }

    @Test
    void batchReplaceMergeAndClearKeepManualAndAccurateHistory() throws Exception {
        json(
                send(
                        "POST",
                        "/users/me/schedule-entries",
                        student,
                        manual("Manual", 1, "09:00", "10:00")),
                201);
        Map<String, Object> manualKey = row("Thứ 2", "09:00", "10:00", "");
        Map<String, Object> imported = row("Thứ 3", "07:30", "08:30", "CS1");
        JsonNode first =
                json(
                        send(
                                "POST",
                                "/users/me/schedule-entries/batch",
                                student,
                                batch("REPLACE", List.of(manualKey, imported, imported))),
                        201);
        assertEquals(1, first.get("addedCount").asInt());
        assertEquals(2, first.get("skippedCount").asInt());
        assertEquals(
                "07:30",
                jdbc.queryForObject(
                        "select to_char(start_time, 'HH24:MI') from schedule_entries where"
                                + " user_id=? and subject_code='CS1'",
                        String.class,
                        student.getId()));
        JsonNode merge =
                json(
                        send(
                                "POST",
                                "/users/me/schedule-entries/batch",
                                student,
                                batch("MERGE", List.of(manualKey, imported, imported))),
                        201);
        assertEquals(0, merge.get("addedCount").asInt());
        assertEquals(3, merge.get("skippedCount").asInt());
        JsonNode replace =
                json(
                        send(
                                "POST",
                                "/users/me/schedule-entries/batch",
                                student,
                                batch(
                                        "REPLACE",
                                        List.of(row("Chủ Nhật", "11:00", "12:00", "CS2")))),
                        201);
        assertEquals(1, replace.get("replacedCount").asInt());
        assertEquals(2, countEntries(student));
        JsonNode history =
                json(
                        send(
                                "GET",
                                "/users/me/schedule-imports?semesterId=" + semester.getId(),
                                student,
                                null),
                        200);
        assertEquals(3, history.size());
        assertEquals("SUCCESS", history.get(0).get("status").asString());
        assertEquals(2, history.get(0).get("sourceFiles").size());
        JsonNode cleared =
                json(
                        send(
                                "DELETE",
                                "/users/me/schedule-entries/imported?semesterId="
                                        + semester.getId(),
                                student,
                                null),
                        200);
        assertEquals(1, cleared.get("deletedCount").asInt());
        assertEquals(1, countEntries(student));
        assertEquals(3, countHistory());
    }

    @Test
    void invalidBatchReportsAllRowsAndNeverReplacesExistingData() throws Exception {
        json(
                send(
                        "POST",
                        "/users/me/schedule-entries",
                        student,
                        manual("Keep", 1, "09:00", "10:00")),
                201);
        Map<String, Object> invalid = new HashMap<>(row("Bad day", "25:00", "08:00", ""));
        invalid.put("date", "31/02/2026");
        invalid.put("subjectName", "x".repeat(151));
        Map<String, Object> invalidTwo = new HashMap<>(row("Thứ 2", "10:00", "09:00", ""));
        invalidTwo.put("dayOfWeek", 1);
        invalidTwo.remove("date");
        JsonNode errors =
                json(
                                send(
                                        "POST",
                                        "/users/me/schedule-entries/batch",
                                        student,
                                        batch("REPLACE", List.of(invalid, invalidTwo))),
                                422)
                        .get("details")
                        .get("errors");
        Set<Integer> indexes = new HashSet<>();
        for (JsonNode error : errors) indexes.add(error.get("rowIndex").asInt());
        assertEquals(Set.of(0, 1), indexes);
        assertEquals(
                422,
                send("POST", "/users/me/schedule-entries/batch", student, batch("MERGE", List.of()))
                        .statusCode());
        assertEquals(
                422,
                send(
                                "POST",
                                "/users/me/schedule-entries/batch",
                                student,
                                batch(
                                        "MERGE",
                                        Collections.nCopies(
                                                2001, row("Thứ 2", "07:30", "08:30", ""))))
                        .statusCode());
        Map<String, Object> tooManyFiles =
                batch("MERGE", List.of(row("Thứ 2", "07:30", "08:30", "")));
        tooManyFiles.put("sourceFiles", Collections.nCopies(21, "x.pdf"));
        assertEquals(
                422,
                send("POST", "/users/me/schedule-entries/batch", student, tooManyFiles)
                        .statusCode());
        assertEquals(1, countEntries(student));
        assertEquals(0, countHistory());
    }

    @Test
    void byteLimitRejectsFixedAndChunkedBodiesAndDoesNotBypassAuthentication() throws Exception {
        byte[] bytes =
                ("{\"padding\":\"" + "界".repeat(360000) + "\"}")
                        .getBytes(java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(bytes.length > 1024 * 1024);
        for (boolean chunked : List.of(false, true)) {
            HttpRequest.BodyPublisher body = HttpRequest.BodyPublishers.ofByteArray(bytes);
            if (chunked)
                body =
                        HttpRequest.BodyPublishers.ofInputStream(
                                () -> new ByteArrayInputStream(bytes));
            HttpRequest request =
                    builder("/users/me/schedule-entries/batch", student).POST(body).build();
            HttpResponse<String> response =
                    client.send(request, HttpResponse.BodyHandlers.ofString());
            assertEquals(413, response.statusCode());
            assertEquals(
                    "IMPORT_TOO_LARGE", mapper.readTree(response.body()).get("error").asString());
        }
        assertEquals(
                401,
                client.send(
                                builder("/users/me/schedule-entries/batch", null)
                                        .POST(HttpRequest.BodyPublishers.ofByteArray(bytes))
                                        .build(),
                                HttpResponse.BodyHandlers.ofString())
                        .statusCode());
        assertEquals(0, countEntries(student));
        assertEquals(0, countHistory());
    }

    @Test
    void adminImportUsesOwnerUuidAndAggregateAndHistoryFilters() throws Exception {
        assertEquals(
                403,
                send(
                                "POST",
                                "/users/" + lecturer.getId() + "/schedule-entries/batch",
                                student,
                                batch("MERGE", List.of(row("Thứ 7", "07:30", "08:30", "CS"))))
                        .statusCode());
        json(
                send(
                        "POST",
                        "/users/" + lecturer.getId() + "/schedule-entries/batch",
                        admin,
                        batch("MERGE", List.of(row("Thứ 7", "07:30", "08:30", "CS")))),
                201);
        JsonNode own =
                json(
                        send(
                                "GET",
                                "/users/me/schedule-imports?semesterId=" + semester.getId(),
                                lecturer,
                                null),
                        200);
        assertEquals(1, own.size());
        JsonNode all =
                json(
                        send(
                                "GET",
                                "/schedule-imports?userId="
                                        + lecturer.getId()
                                        + "&semesterId="
                                        + semester.getId(),
                                admin,
                                null),
                        200);
        assertEquals(1, all.get("totalElements").asInt());
        assertEquals(
                admin.getId().toString(), all.get("content").get(0).get("uploadedBy").asString());
        assertEquals(
                lecturer.getId().toString(),
                all.get("content").get(0).get("targetUserId").asString());
        JsonNode entries =
                json(
                        send(
                                "GET",
                                "/schedule-entries?semesterId="
                                        + semester.getId()
                                        + "&role=LECTURER&department=CS",
                                admin,
                                null),
                        200);
        assertEquals(1, entries.get("totalElements").asInt());
        assertEquals(
                lecturer.getId().toString(),
                entries.get("content").get(0).get("ownerId").asString());
        assertEquals(
                0,
                json(
                                send(
                                        "GET",
                                        "/schedule-entries?semesterId="
                                                + semester.getId()
                                                + "&role=STUDENT",
                                        admin,
                                        null),
                                200)
                        .get("totalElements")
                        .asInt());
        assertEquals(403, send("GET", "/schedule-imports", lecturer, null).statusCode());
        assertEquals(
                422,
                send(
                                "POST",
                                "/users/" + admin.getId() + "/schedule-entries",
                                admin,
                                manual("No", 1, "09:00", "10:00"))
                        .statusCode());
        assertEquals(
                409,
                send("PATCH", "/users/" + lecturer.getId(), admin, Map.of("role", "ADMIN"))
                        .statusCode());
        jdbc.update("update users set is_active=false where id=?", lecturer.getId());
        assertEquals(
                403,
                send(
                                "POST",
                                "/users/" + lecturer.getId() + "/schedule-entries",
                                admin,
                                manual("Inactive", 1, "09:00", "10:00"))
                        .statusCode());
    }

    @Test
    void concurrentReplaceRequestsCannotMixBatches() throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            var first =
                    pool.submit(
                            () -> {
                                start.await();
                                return send(
                                                "POST",
                                                "/users/me/schedule-entries/batch",
                                                student,
                                                batch(
                                                        "REPLACE",
                                                        List.of(
                                                                row("Thứ 2", "07:30", "08:30", "A"),
                                                                row(
                                                                        "Thứ 2", "08:30", "09:30",
                                                                        "A"))))
                                        .statusCode();
                            });
            var second =
                    pool.submit(
                            () -> {
                                start.await();
                                return send(
                                                "POST",
                                                "/users/me/schedule-entries/batch",
                                                student,
                                                batch(
                                                        "REPLACE",
                                                        List.of(
                                                                row("Thứ 3", "07:30", "08:30", "B"),
                                                                row(
                                                                        "Thứ 3", "08:30", "09:30",
                                                                        "B"))))
                                        .statusCode();
                            });
            start.countDown();
            assertEquals(201, first.get(15, TimeUnit.SECONDS));
            assertEquals(201, second.get(15, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
        assertEquals(2, countEntries(student));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(distinct subject_code) from schedule_entries where user_id=?",
                        Integer.class,
                        student.getId()));
        assertEquals(2, countHistory());
        assertEquals(
                2,
                jdbc.queryForObject(
                        "select sum(rows_replaced) from schedule_imports where semester_id=?",
                        Integer.class,
                        semester.getId()));
    }

    @Test
    void confirmedBookingBlocksWeeklyScheduleAndAllowsAdjacentTimes() throws Exception {
        UUID slot = UUID.randomUUID(), booking = UUID.randomUUID();
        Instant from =
                LocalDate.of(2026, 11, 2)
                        .atTime(9, 0)
                        .atZone(ZoneId.of("Asia/Ho_Chi_Minh"))
                        .toInstant();
        jdbc.update(
                "insert into slots(id,lecturer_id,start_at,end_at) values (?,?,?,?)",
                slot,
                lecturer.getId(),
                java.sql.Timestamp.from(from),
                java.sql.Timestamp.from(from.plusSeconds(1800)));
        jdbc.update(
                "insert into bookings(id,slot_id,student_id,semester_id,status) values"
                        + " (?,?,?,?,'CONFIRMED')",
                booking,
                slot,
                student.getId(),
                semester.getId());
        assertEquals(
                422,
                send(
                                "POST",
                                "/users/me/schedule-entries",
                                student,
                                manual("Conflict", 1, "09:00", "10:00"))
                        .statusCode());
        assertEquals(
                422,
                send(
                                "POST",
                                "/users/me/schedule-entries",
                                lecturer,
                                manual("Conflict", 1, "09:00", "10:00"))
                        .statusCode());
        User participant = account(UserRole.STUDENT);
        jdbc.update(
                "insert into booking_participants(booking_id,student_id) values (?,?)",
                booking,
                participant.getId());
        assertEquals(
                422,
                send(
                                "POST",
                                "/users/me/schedule-entries",
                                participant,
                                manual("Conflict", 1, "09:00", "10:00"))
                        .statusCode());
        json(
                send(
                        "POST",
                        "/users/me/schedule-entries",
                        student,
                        manual("Adjacent", 1, "09:30", "10:00")),
                201);
        assertEquals(
                422,
                send(
                                "POST",
                                "/users/me/schedule-entries/batch",
                                student,
                                batch("REPLACE", List.of(row("Thứ 2", "09:00", "10:00", "CS"))))
                        .statusCode());
        assertEquals(1, countEntries(student));
        assertEquals(0, countHistory());
    }

    @Test
    void persistenceFailureRollsBackDeletionEntriesAndAuditTogether() throws Exception {
        json(
                send(
                        "POST",
                        "/users/me/schedule-entries/batch",
                        student,
                        batch("REPLACE", List.of(row("Thứ 2", "07:30", "08:30", "Old")))),
                201);
        jdbc.execute(
                "create function p4_test_reject_entry() returns trigger language plpgsql as $$"
                        + " begin if NEW.subject_code='RejectBatch' then raise exception 'Test"
                        + " rollback' using errcode='23514'; end if; return NEW; end $$");
        jdbc.execute(
                "create trigger p4_test_reject_entry before insert on schedule_entries for each row"
                        + " execute function p4_test_reject_entry()");
        try {
            assertEquals(
                    409,
                    send(
                                    "POST",
                                    "/users/me/schedule-entries/batch",
                                    student,
                                    batch(
                                            "REPLACE",
                                            List.of(row("Thứ 3", "07:30", "08:30", "RejectBatch"))))
                            .statusCode());
            assertEquals(1, countEntries(student));
            assertEquals(1, countHistory());
            assertEquals(
                    "Old",
                    jdbc.queryForObject(
                            "select subject_code from schedule_entries where user_id=?",
                            String.class,
                            student.getId()));
        } finally {
            jdbc.execute("drop trigger p4_test_reject_entry on schedule_entries");
            jdbc.execute("drop function p4_test_reject_entry()");
        }
    }

    private User account(UserRole role) {
        User user =
                users.saveAndFlush(
                        User.builder()
                                .email(UUID.randomUUID() + "@p4.test")
                                .fullName("P4 " + role)
                                .role(role)
                                .department("CS")
                                .passwordHash("not-used-by-this-test")
                                .build());
        accountIds.add(user.getId());
        return user;
    }

    private int countEntries(User user) {
        return jdbc.queryForObject(
                "select count(*) from schedule_entries where user_id=?",
                Integer.class,
                user.getId());
    }

    private int countHistory() {
        return jdbc.queryForObject(
                "select count(*) from schedule_imports where semester_id=?",
                Integer.class,
                semester.getId());
    }

    private Map<String, Object> manual(String title, int day, String start, String end) {
        return Map.of(
                "semesterId",
                semester.getId().toString(),
                "title",
                title,
                "dayOfWeek",
                day,
                "startTime",
                start,
                "endTime",
                end,
                "room",
                "LAB 1");
    }

    private Map<String, Object> row(String day, String start, String end, String code) {
        Map<String, Object> row = new HashMap<>();
        row.put("day", day);
        row.put("date", null);
        row.put("startTime", start);
        row.put("endTime", end);
        row.put("subjectCode", code);
        row.put("subjectName", "Course");
        row.put("group", "E");
        row.put("room", "LAB 1");
        row.put("lecturerName", "Teacher");
        return row;
    }

    private Map<String, Object> batch(String mode, List<?> rows) {
        Map<String, Object> batch = new HashMap<>();
        batch.put("semesterId", semester.getId().toString());
        batch.put("mode", mode);
        batch.put("rows", rows);
        batch.put("sourceFiles", List.of("lecture.pdf", "lab.pdf"));
        return batch;
    }

    private HttpRequest.Builder builder(String path, User user) {
        HttpRequest.Builder builder =
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
                        .header("Content-Type", "application/json")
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
            builder.header(
                    "Authorization",
                    "Bearer "
                            + encoder.encode(
                                            JwtEncoderParameters.from(
                                                    JwsHeader.with(MacAlgorithm.HS256).build(),
                                                    claims))
                                    .getTokenValue());
        }
        return builder;
    }

    private HttpResponse<String> send(String method, String path, User user, Object body)
            throws Exception {
        return client.send(
                builder(path, user)
                        .method(
                                method,
                                body == null
                                        ? HttpRequest.BodyPublishers.noBody()
                                        : HttpRequest.BodyPublishers.ofString(
                                                mapper.writeValueAsString(body)))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> response, int expected) {
        assertEquals(expected, response.statusCode(), response.body());
        return mapper.readTree(response.body());
    }
}
