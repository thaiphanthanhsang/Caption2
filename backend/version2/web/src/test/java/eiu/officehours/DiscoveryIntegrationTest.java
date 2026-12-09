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
            "spring.jpa.properties.hibernate.generate_statistics=true"
        })
@ActiveProfiles("test")
@Import(DiscoveryIntegrationTest.FixedTimeConfiguration.class)
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class DiscoveryIntegrationTest {
    static final Instant NOW = Instant.parse("2026-10-26T00:00:00Z");

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedTimeConfiguration {
        @Bean
        @Primary
        Clock discoveryTestClock() {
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

    @BeforeEach
    void setup() {
        student = account(UserRole.STUDENT, "Student");
        otherStudent = account(UserRole.STUDENT, "Other student");
        lecturer = account(UserRole.LECTURER, "P6 Alice");
        otherLecturer = account(UserRole.LECTURER, "P6 Bob");
        admin = account(UserRole.ADMIN, "Admin");
        semester =
                semesters.saveAndFlush(
                        Semester.builder()
                                .name("P6")
                                .startDate(LocalDate.of(2026, 10, 1))
                                .endDate(LocalDate.of(2027, 1, 15))
                                .build());
        terms.add(semester.getId());
        jdbc.update("update semesters set is_active=false where is_active=true");
        jdbc.update("update semesters set is_active=true where id=?", semester.getId());
    }

    @AfterEach
    void cleanup() {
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
    void publicReturnsOnlyFourFieldsAndNeverPersonalConflictOrPrivateLink() throws Exception {
        UUID slot = slot(lecturer, "2026-10-26T02:00:00Z");
        busy(student, "09:00", "09:30");
        JsonNode rows = json(get("/public/office-hours", null), 200).get("content");
        assertEquals(1, rows.size());
        assertEquals(4, rows.get(0).size());
        assertEquals("P6 Alice", rows.get(0).get("lecturerName").asString());
        assertFalse(rows.toString().contains("private.example"));
        assertEquals(0, lecturerSlots(student).size());
        assertEquals(1, lecturerSlots(otherStudent).size());
        JsonNode detail = json(get("/slots/" + slot, student), 200);
        assertTrue(detail.get("available").asBoolean());
        assertTrue(detail.get("conflict").asBoolean());
        assertFalse(detail.has("meetingUrl"));
    }

    @Test
    void publicationStatusPastAndInactiveLecturersAreExcluded() throws Exception {
        UUID withdrawn = slot(lecturer, "2026-10-26T02:00:00Z");
        jdbc.update("update slots set published=false where id=?", withdrawn);
        UUID full = slot(lecturer, "2026-10-26T03:00:00Z");
        jdbc.update("update slots set status='FULL' where id=?", full);
        slot(lecturer, "2026-10-25T02:00:00Z");
        slot(otherLecturer, "2026-10-26T02:00:00Z");
        jdbc.update("update users set is_active=false where id=?", otherLecturer.getId());
        assertEquals(0, lecturerSlots(student).size());
        assertFalse(json(get("/slots/" + withdrawn, student), 200).get("available").asBoolean());
        assertEquals(404, get("/lecturers/" + otherLecturer.getId(), student).statusCode());
        assertEquals(0, json(get("/public/office-hours", null), 200).get("totalElements").asInt());
    }

    @Test
    void confirmedLecturerCommitmentBlocksEvenStaleOpenSlotButCancelledDoesNot() throws Exception {
        UUID slot = slot(lecturer, "2026-10-26T02:00:00Z");
        UUID booking = book(slot, otherStudent, "CONFIRMED");
        assertEquals(0, lecturerSlots(student).size());
        jdbc.update("update bookings set status='CANCELLED' where id=?", booking);
        assertEquals(1, lecturerSlots(student).size());
    }

    @Test
    void pendingOwnGroupAndConfirmedOtherLecturerCommitmentsArePersonal() throws Exception {
        UUID target = slot(lecturer, "2026-10-26T02:00:00Z");
        UUID other = slot(otherLecturer, "2026-10-26T02:00:00Z");
        UUID booking = book(other, otherStudent, "CONFIRMED");
        jdbc.update(
                "insert into booking_participants(booking_id,student_id) values (?,?)",
                booking,
                student.getId());
        assertEquals(0, lecturerSlots(student).size());
        assertEquals(1, json(get("/public/office-hours", null), 200).get("content").size());
        jdbc.update("update bookings set status='CANCELLED' where id=?", booking);
        assertEquals(1, lecturerSlots(student).size());
        book(target, student, "PENDING");
        assertEquals(0, lecturerSlots(student).size());
        assertEquals(1, lecturerSlots(otherStudent).size());
    }

    @Test
    void offersReserveForEveryoneExpiryIsReadOnlyAndQueueCountIsAnonymous() throws Exception {
        UUID slot = slot(lecturer, "2026-10-26T02:00:00Z");
        jdbc.update(
                "insert into"
                        + " waitlist_entries(slot_id,student_id,status,offered_at,offer_expires_at)"
                        + " values (?,?,'OFFERED',?,?)",
                slot,
                student.getId(),
                java.sql.Timestamp.from(NOW),
                java.sql.Timestamp.from(NOW.plusSeconds(60)));
        assertEquals(0, lecturerSlots(student).size());
        assertEquals(0, lecturerSlots(otherStudent).size());
        assertEquals(1, json(get("/slots/" + slot, student), 200).get("waitlistCount").asInt());
        jdbc.update(
                "update waitlist_entries set offer_expires_at=? where slot_id=?",
                java.sql.Timestamp.from(NOW),
                slot);
        assertEquals(1, lecturerSlots(student).size());
        assertEquals(0, json(get("/slots/" + slot, student), 200).get("waitlistCount").asInt());
        assertEquals(
                "OFFERED",
                jdbc.queryForObject(
                        "select status::text from waitlist_entries where slot_id=?",
                        String.class,
                        slot));
    }

    @Test
    void teachingAndBlockSubtractButAddOverridesBlock() throws Exception {
        UUID target = slot(lecturer, "2026-10-26T02:00:00Z");
        busy(lecturer, "09:00", "09:30");
        assertEquals(0, lecturerSlots(student).size());
        jdbc.update("delete from schedule_entries where user_id=?", lecturer.getId());
        jdbc.update(
                "insert into"
                    + " availability_exceptions(lecturer_id,exception_date,type,start_time,end_time)"
                    + " values (?,'2026-10-26','BLOCK','09:00','10:00')",
                lecturer.getId());
        assertEquals(0, lecturerSlots(student).size());
        UUID add = UUID.randomUUID();
        jdbc.update(
                "insert into"
                    + " availability_exceptions(id,lecturer_id,exception_date,type,start_time,end_time)"
                    + " values (?,?,'2026-10-26','ADD','09:00','09:30')",
                add,
                lecturer.getId());
        jdbc.update("update slots set exception_id=? where id=?", add, target);
        assertEquals(1, lecturerSlots(student).size());
    }

    @Test
    void directoryFiltersBeforePaginationAndEscapesWildcards() throws Exception {
        slot(lecturer, "2026-10-26T02:00:00Z");
        slot(otherLecturer, "2026-10-27T02:00:00Z");
        JsonNode page =
                json(
                        get(
                                "/lecturers?q=P6&availableOnly=true&dayOfWeek=2&size=1&sort=name,desc",
                                student),
                        200);
        assertEquals(1, page.get("totalElements").asInt());
        assertEquals(
                otherLecturer.getId().toString(), page.get("content").get(0).get("id").asString());
        assertEquals(0, json(get("/lecturers?q=%25", student), 200).get("totalElements").asInt());
        assertEquals(400, get("/lecturers?dayOfWeek=8", student).statusCode());
    }

    @Test
    void adminSearchShowsWithdrawnWithStablePagingAndRejectsOtherRoles() throws Exception {
        UUID slot = slot(lecturer, "2026-10-26T02:00:00Z");
        jdbc.update("update slots set published=false where id=?", slot);
        assertEquals(403, get("/slots", student).statusCode());
        JsonNode page =
                json(
                        get(
                                "/slots?availableOnly=false&size=1&lecturerId=" + lecturer.getId(),
                                admin),
                        200);
        assertEquals(1, page.get("totalElements").asInt());
        assertFalse(page.get("content").get(0).get("published").asBoolean());
        assertFalse(page.get("content").get(0).has("meetingUrl"));
        assertEquals(400, get("/slots?sort=meetingUrl", admin).statusCode());
    }

    @Test
    void strictIsoWeekDateBoundsAndSemesterScope() throws Exception {
        slot(lecturer, "2027-01-01T02:00:00Z");
        String path = "/lecturers/" + lecturer.getId() + "/slots";
        assertEquals(1, json(get(path + "?week=2026-W53", student), 200).size());
        for (String query :
                List.of(
                        "week=2025-W53",
                        "week=2026-W00",
                        "week=2026-W54",
                        "from=2026-10-26",
                        "from=2026-10-01&to=2026-11-01",
                        "week=2026-W44&from=2026-10-26&to=2026-10-27"))
            assertEquals(400, get(path + "?" + query, student).statusCode(), query);
        assertEquals(0, json(get(path + "?from=2027-02-01&to=2027-02-03", student), 200).size());
    }

    @Test
    void suggestionsTodayAndNoActiveSemesterHaveActualContracts() throws Exception {
        slot(lecturer, "2026-10-26T02:00:00Z");
        slot(lecturer, "2026-10-27T02:00:00Z");
        JsonNode page = json(get("/users/me/suggested-slots?category=CS&size=1", student), 200);
        assertEquals(2, page.get("totalElements").asInt());
        assertFalse(page.get("content").get(0).has("conflictFree"));
        assertTrue(page.get("content").get(0).get("isConflictFree").asBoolean());
        assertEquals(1, json(get("/users/me/available-slots/today", student), 200).size());
        assertEquals(
                0,
                json(get("/users/me/suggested-slots?category=MATH", student), 200)
                        .get("totalElements")
                        .asInt());
        assertEquals(403, get("/users/me/suggested-slots", lecturer).statusCode());
        assertEquals(400, get("/users/me/suggested-slots?size=21", student).statusCode());
        jdbc.update("update semesters set is_active=false where id=?", semester.getId());
        assertEquals(0, json(get("/public/office-hours", null), 200).get("totalElements").asInt());
        assertEquals(
                0,
                json(get("/users/me/suggested-slots", student), 200).get("totalElements").asInt());
        assertEquals(0, json(get("/users/me/available-slots/today", student), 200).size());
        assertEquals(200, get("/lecturers", student).statusCode());
        assertEquals(404, get("/lecturers?availableOnly=true", student).statusCode());
    }

    @Test
    void sourceGridSemesterBoundsAndLocalMidnightAreRespected() throws Exception {
        UUID valid = slot(lecturer, "2026-10-26T01:00:00Z");
        UUID wrong = slot(lecturer, "2026-10-26T02:10:00Z");
        UUID rule = UUID.randomUUID();
        jdbc.update(
                "insert into"
                    + " availability_rules(id,lecturer_id,semester_id,day_of_week,start_time,end_time,slot_minutes,effective_from)"
                    + " values (?,?,?,1,'08:00','11:00',30,'2026-10-01')",
                rule,
                lecturer.getId(),
                semester.getId());
        jdbc.update("update slots set rule_id=? where id in (?,?)", rule, valid, wrong);
        assertEquals(1, lecturerSlots(student).size());
        UUID late =
                slot(
                        otherLecturer,
                        "2026-10-26T16:40:00Z"); // 23:40 -> 00:10 local: not wholly today.
        assertEquals(1, json(get("/users/me/available-slots/today", student), 200).size());
        assertEquals(200, get("/slots/" + late, student).statusCode());
        slot(lecturer, "2027-01-16T02:00:00Z");
        assertEquals(
                0,
                json(get("/lecturers/" + lecturer.getId() + "/slots?week=2027-W02", student), 200)
                        .size());
    }

    @Test
    void boundedCandidateScanFailsExplicitlyInsteadOfReturningPartialPage() throws Exception {
        jdbc.update(
                "insert into slots(lecturer_id,start_at,end_at) select ?, ?::timestamptz + n *"
                        + " interval '1 minute', ?::timestamptz + (n+1) * interval '1 minute' from"
                        + " generate_series(0,20000) n",
                lecturer.getId(),
                "2026-10-26T01:00:00Z",
                "2026-10-26T01:00:00Z");
        JsonNode error = json(get("/slots?from=2026-10-26&to=2026-11-25", admin), 422);
        assertEquals("DISCOVERY_LIMIT_EXCEEDED", error.get("error").asString());
    }

    @Test
    void pilotQueriesStayBatchedAndMeasureWarmEndpointP95() throws Exception {
        // Fixture pilot: 14 lecturers, 420 slots/tuần. Không biến số đo local thành SLA production.
        List<User> faculty = new ArrayList<>(List.of(lecturer, otherLecturer));
        for (int index = 0; index < 12; index++)
            faculty.add(account(UserRole.LECTURER, "Pilot " + index));
        for (User user : faculty)
            jdbc.update(
                    "insert into slots(lecturer_id,start_at,end_at) select ?,"
                        + " '2026-10-26T02:00:00Z'::timestamptz + day * interval '1 day' + n *"
                        + " interval '30 minutes', '2026-10-26T02:30:00Z'::timestamptz + day *"
                        + " interval '1 day' + n * interval '30 minutes' from generate_series(0,4)"
                        + " day cross join generate_series(0,5) n",
                    user.getId());
        String path = "/lecturers/" + lecturer.getId() + "/slots";
        for (int index = 0; index < 5; index++) json(get(path, student), 200);
        org.hibernate.stat.Statistics statistics =
                entityManagerFactory.unwrap(org.hibernate.SessionFactory.class).getStatistics();
        statistics.clear();
        assertEquals(30, json(get(path, student), 200).size());
        long oneLecturerQueries = statistics.getPrepareStatementCount();
        statistics.clear();
        assertEquals(6, json(get("/users/me/suggested-slots", student), 200).get("content").size());
        long allLecturersQueries = statistics.getPrepareStatementCount();
        assertTrue(
                allLecturersQueries <= oneLecturerQueries + 2,
                "Avoid per-lecturer/slot query growth: "
                        + oneLecturerQueries
                        + " vs "
                        + allLecturersQueries);
        List<Double> elapsed = new ArrayList<>();
        for (int index = 0; index < 20; index++) {
            long start = System.nanoTime();
            json(get(path, student), 200);
            elapsed.add((System.nanoTime() - start) / 1_000_000.0);
        }
        Collections.sort(elapsed);
        double p95 = elapsed.get((int) Math.ceil(elapsed.size() * 0.95) - 1);
        System.out.printf(
                Locale.ROOT,
                "P6_PILOT lecturers=14 slots=420 samples=20 weekQueries=%d suggestionsQueries=%d"
                        + " weekP95Ms=%.2f%n",
                oneLecturerQueries,
                allLecturersQueries,
                p95);
        assertTrue(p95 < 300, "Pilot weekly endpoint p95 exceeded 300 ms: " + p95);
    }

    private JsonNode lecturerSlots(User user) throws Exception {
        return json(get("/lecturers/" + lecturer.getId() + "/slots", user), 200);
    }

    private User account(UserRole role, String name) {
        User user =
                users.saveAndFlush(
                        User.builder()
                                .email(UUID.randomUUID() + "@p6.test")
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
        return client.send(request.GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private JsonNode json(HttpResponse<String> response, int expected) {
        assertEquals(expected, response.statusCode(), response.body());
        return mapper.readTree(response.body());
    }
}
