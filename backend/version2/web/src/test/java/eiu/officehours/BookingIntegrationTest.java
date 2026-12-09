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
@Import(BookingIntegrationTest.FixedTimeConfiguration.class)
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class BookingIntegrationTest {
    static final Instant NOW = Instant.parse("2026-10-26T00:00:00Z");

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedTimeConfiguration {
        @Bean
        @Primary
        Clock bookingTestClock() {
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
    void requestListDetailAndPrivacyAreScopedAndPendingDoesNotReserve() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        JsonNode first = create(slot, student), second = create(slot, otherStudent);
        assertEquals("PENDING", first.get("status").asString());
        assertTrue(first.get("meetingUrl").isNull());
        assertEquals(1, json(get("/bookings", student), 200).get("totalElements").asInt());
        assertEquals(2, json(get("/bookings", lecturer), 200).get("totalElements").asInt());
        assertEquals(2, json(get("/bookings", admin), 200).get("totalElements").asInt());
        JsonNode secondPage = json(get("/bookings?size=1&page=1&sort=createdAt,desc", admin), 200);
        assertEquals(2, secondPage.get("totalElements").asInt());
        assertEquals(2, secondPage.get("totalPages").asInt());
        assertEquals(1, secondPage.get("content").size());
        String filtered =
                "/bookings?size=1&status=PENDING&lecturerId="
                        + lecturer.getId()
                        + "&studentId="
                        + student.getId()
                        + "&from=2026-10-28&to=2026-10-28";
        assertEquals(1, json(get(filtered, admin), 200).get("totalElements").asInt());
        assertEquals(404, get("/bookings/" + id(first), otherStudent).statusCode());
        assertEquals(404, get("/bookings/" + id(second) + "/timeline", student).statusCode());
        assertEquals(403, get("/bookings?studentId=" + otherStudent.getId(), student).statusCode());
        assertEquals(0, json(get("/bookings?q=%25", admin), 200).get("totalElements").asInt());
        assertEquals(400, get("/bookings?sort=student.passwordHash", admin).statusCode());
        assertEquals(400, get("/bookings?from=2026-10-26", student).statusCode());
        assertEquals(
                "OPEN",
                jdbc.queryForObject(
                        "select status::text from slots where id=?", String.class, slot));
    }

    @Test
    void confirmAutoDeclinesOthersAndWritesOrderedRealTimelineAndNotification() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        UUID first = id(create(slot, student)), second = id(create(slot, otherStudent));
        JsonNode confirmed = action(first, "confirm", lecturer);
        assertEquals("CONFIRMED", confirmed.get("status").asString());
        assertEquals("https://private.example/room", confirmed.get("meetingUrl").asString());
        assertEquals("DECLINED", state(second));
        assertEquals(
                409,
                send("POST", "/bookings/" + second + "/confirm", lecturer, null, null)
                        .statusCode());
        JsonNode timeline = json(get("/bookings/" + first + "/timeline", student), 200);
        assertEquals("REQUESTED", timeline.get(0).get("label").asString());
        assertEquals("CONFIRMED", timeline.get(1).get("label").asString());
        assertEquals(2, timeline.size());
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from notifications where user_id=? and"
                                + " type='booking.confirmed'",
                        Integer.class,
                        student.getId()));
        assertTrue(
                json(get("/bookings/" + second + "/timeline", otherStudent), 200)
                        .get(1)
                        .get("relatedBookingId")
                        .isNull());
    }

    @Test
    void duplicateRequestAndChangedStudentClassAreRecheckedAtConfirm() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        UUID booking = id(create(slot, student));
        assertEquals(
                409, send("POST", "/bookings", student, Map.of("slotId", slot), null).statusCode());
        jdbc.update(
                "insert into"
                    + " schedule_entries(user_id,semester_id,title,day_of_week,start_time,end_time)"
                    + " values (?,?,'Class',3,'09:00','09:30')",
                student.getId(),
                semester.getId());
        assertEquals(
                422,
                send("POST", "/bookings/" + booking + "/confirm", lecturer, null, null)
                        .statusCode());
        assertEquals("PENDING", state(booking));
        assertEquals(1, count("booking_events", booking));
        jdbc.update("delete from schedule_entries where user_id=?", student.getId());
        assertEquals("CONFIRMED", action(booking, "confirm", lecturer).get("status").asString());
    }

    @Test
    void newRequestsRespectPublicationOffersPastAndParticipantValidation() throws Exception {
        UUID withdrawn = slot(lecturer, "2026-10-28T02:00:00Z");
        jdbc.update("update slots set published=false where id=?", withdrawn);
        assertEquals(
                409,
                send("POST", "/bookings", student, Map.of("slotId", withdrawn), null).statusCode());
        UUID offered = slot(lecturer, "2026-10-28T03:00:00Z");
        jdbc.update(
                "insert into"
                        + " waitlist_entries(slot_id,student_id,status,offered_at,offer_expires_at)"
                        + " values (?,?,'OFFERED',?,?)",
                offered,
                student.getId(),
                java.sql.Timestamp.from(NOW),
                java.sql.Timestamp.from(NOW.plusSeconds(60)));
        assertEquals(
                409,
                send("POST", "/bookings", student, Map.of("slotId", offered), null).statusCode());
        UUID past = slot(lecturer, "2026-10-25T02:00:00Z");
        assertEquals(
                409, send("POST", "/bookings", student, Map.of("slotId", past), null).statusCode());
        assertEquals(
                400,
                send(
                                "POST",
                                "/bookings",
                                student,
                                Map.of(
                                        "slotId",
                                        offered,
                                        "participantEmails",
                                        List.of("x@example.test")),
                                null)
                        .statusCode());
        assertEquals(
                403,
                send("POST", "/bookings", lecturer, Map.of("slotId", offered), null).statusCode());
    }

    @Test
    void withdrawalAloneDoesNotInvalidateExistingPendingButTeachingDoes() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        UUID booking = id(create(slot, student));
        jdbc.update("update slots set published=false where id=?", slot);
        assertEquals("CONFIRMED", action(booking, "confirm", lecturer).get("status").asString());
        UUID second = slot(lecturer, "2026-10-28T03:00:00Z");
        UUID pending = id(create(second, otherStudent));
        jdbc.update(
                "insert into"
                    + " schedule_entries(user_id,semester_id,title,day_of_week,start_time,end_time)"
                    + " values (?,?,'Teaching',3,'10:00','10:30')",
                lecturer.getId(),
                semester.getId());
        assertEquals(
                409,
                send("POST", "/bookings/" + pending + "/confirm", lecturer, null, null)
                        .statusCode());
        assertEquals("PENDING", state(pending));
    }

    @Test
    void cancelNoticeBoundaryAdminOverrideAndTerminalTransitionsAreEnforced() throws Exception {
        UUID close = slot(lecturer, "2026-10-26T02:00:00Z");
        UUID booking = id(create(close, student));
        assertEquals(
                422,
                send("POST", "/bookings/" + booking + "/cancel", student, null, null).statusCode());
        assertEquals(
                422,
                send("POST", "/bookings/" + booking + "/cancel", admin, null, null).statusCode());
        JsonNode cancelled =
                json(
                        send(
                                "POST",
                                "/bookings/" + booking + "/cancel",
                                admin,
                                Map.of("reason", "Urgent support correction"),
                                null),
                        200);
        assertEquals("CANCELLED", cancelled.get("status").asString());
        assertEquals(
                409,
                send("POST", "/bookings/" + booking + "/confirm", lecturer, null, null)
                        .statusCode());
        UUID edge = slot(lecturer, "2026-10-27T00:00:00Z");
        UUID exact = id(create(edge, student));
        assertEquals("CANCELLED", action(exact, "cancel", student).get("status").asString());
    }

    @Test
    void cancellationReopensOnlyFullSlotAndNeverRepublishesWithdrawnSource() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        UUID booking = id(create(slot, student));
        action(booking, "confirm", lecturer);
        jdbc.update("update slots set published=false where id=?", slot);
        action(booking, "cancel", student);
        assertEquals(
                "OPEN",
                jdbc.queryForObject(
                        "select status::text from slots where id=?", String.class, slot));
        assertFalse(
                jdbc.queryForObject("select published from slots where id=?", Boolean.class, slot));
        assertEquals(
                409,
                send("POST", "/bookings", otherStudent, Map.of("slotId", slot), null).statusCode());
    }

    @Test
    void rescheduleCreatesReplacementWithAtomicHistoryAndRetrySnapshot() throws Exception {
        UUID original = slot(lecturer, "2026-10-28T02:00:00Z"),
                target = slot(lecturer, "2026-10-29T02:00:00Z");
        UUID old = id(create(original, student));
        action(old, "confirm", lecturer);
        Map<String, Object> body = Map.of("newSlotId", target);
        JsonNode replacement =
                json(
                        send(
                                "POST",
                                "/bookings/" + old + "/reschedule",
                                student,
                                body,
                                "move-once"),
                        200);
        assertEquals("CANCELLED", state(old));
        assertEquals("PENDING", replacement.get("status").asString());
        assertEquals(
                original.toString(),
                json(get("/bookings/" + old, student), 200).get("slotId").asString());
        assertEquals(target.toString(), replacement.get("slotId").asString());
        action(id(replacement), "confirm", lecturer);
        assertEquals(
                replacement,
                json(
                        send(
                                "POST",
                                "/bookings/" + old + "/reschedule",
                                student,
                                body,
                                "move-once"),
                        200));
        assertEquals(3, count("booking_events", old));
        assertEquals(
                409,
                send(
                                "POST",
                                "/bookings/" + old + "/reschedule",
                                student,
                                Map.of("newSlotId", original),
                                "move-once")
                        .statusCode());
    }

    @Test
    void failedTargetKeepsConfirmedBookingSlotAndAuditUnchanged() throws Exception {
        UUID oldSlot = slot(lecturer, "2026-10-28T02:00:00Z"),
                target = slot(lecturer, "2026-10-29T02:00:00Z");
        UUID booking = id(create(oldSlot, student));
        action(booking, "confirm", lecturer);
        jdbc.update("update slots set published=false where id=?", target);
        assertEquals(
                409,
                send(
                                "POST",
                                "/bookings/" + booking + "/reschedule",
                                student,
                                Map.of("newSlotId", target),
                                "failed-move")
                        .statusCode());
        assertEquals("CONFIRMED", state(booking));
        assertEquals(2, count("booking_events", booking));
        assertEquals(
                "FULL",
                jdbc.queryForObject(
                        "select status::text from slots where id=?", String.class, oldSlot));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from booking_idempotency where actor_id=?",
                        Integer.class,
                        student.getId()));
    }

    @Test
    void databaseFailureAfterCancellationRollsBackReplacementEventsAndNotifications()
            throws Exception {
        UUID oldSlot = slot(lecturer, "2026-10-28T02:00:00Z"),
                target = slot(lecturer, "2026-10-29T02:00:00Z");
        UUID booking = id(create(oldSlot, student));
        action(booking, "confirm", lecturer);
        jdbc.execute(
                "create function p7_reject_replacement() returns trigger language plpgsql as $$"
                        + " begin if NEW.slot_id='"
                        + target
                        + "'::uuid then raise exception 'p7 rollback fixture'; end if; return NEW;"
                        + " end $$");
        jdbc.execute(
                "create trigger p7_replacement_guard before insert on bookings for each row execute"
                        + " function p7_reject_replacement()");
        try {
            assertEquals(
                    500,
                    send(
                                    "POST",
                                    "/bookings/" + booking + "/reschedule",
                                    student,
                                    Map.of("newSlotId", target),
                                    "rollback-key")
                            .statusCode());
        } finally {
            jdbc.execute("drop trigger p7_replacement_guard on bookings");
            jdbc.execute("drop function p7_reject_replacement()");
        }
        assertEquals("CONFIRMED", state(booking));
        assertEquals(2, count("booking_events", booking));
        assertEquals(
                "FULL",
                jdbc.queryForObject(
                        "select status::text from slots where id=?", String.class, oldSlot));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=?", Integer.class, target));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from booking_idempotency where actor_id=?",
                        Integer.class,
                        student.getId()));
    }

    @Test
    void idempotencyReplayReturnsOriginalResponseWithoutDuplicateSideEffects() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        Map<String, Object> body = Map.of("slotId", slot, "topic", "Original");
        JsonNode first = json(send("POST", "/bookings", student, body, "request-once"), 201);
        action(id(first), "confirm", lecturer);
        assertEquals(first, json(send("POST", "/bookings", student, body, "request-once"), 201));
        assertEquals(
                409,
                send(
                                "POST",
                                "/bookings",
                                student,
                                Map.of("slotId", slot, "topic", "Changed"),
                                "request-once")
                        .statusCode());
        assertEquals(400, send("POST", "/bookings", student, body, "bad key").statusCode());
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=?", Integer.class, slot));
        assertEquals(2, count("booking_events", id(first)));
    }

    @Test
    void completionNoShowAndMeetingRecordStayConsistentAndDeduplicate() throws Exception {
        UUID past = slot(lecturer, "2026-10-25T02:00:00Z");
        UUID booking = book(past, student, "CONFIRMED");
        JsonNode complete = action(booking, "complete", lecturer);
        assertEquals("COMPLETED", complete.get("status").asString());
        assertEquals(
                409,
                send("POST", "/bookings/" + booking + "/no-show", lecturer, null, null)
                        .statusCode());
        assertEquals(
                422,
                send(
                                "PATCH",
                                "/bookings/" + booking + "/meeting-record",
                                lecturer,
                                Map.of("attended", false),
                                null)
                        .statusCode());
        Map<String, Object> record = Map.of("attended", true, "notes", "Discussed capstone scope");
        JsonNode saved =
                json(
                        send(
                                "PATCH",
                                "/bookings/" + booking + "/meeting-record",
                                lecturer,
                                record,
                                null),
                        200);
        assertEquals(
                saved,
                json(
                        send(
                                "PATCH",
                                "/bookings/" + booking + "/meeting-record",
                                lecturer,
                                record,
                                null),
                        200));
        assertEquals(saved, json(get("/bookings/" + booking + "/meeting-record", student), 200));
        assertEquals(2, count("booking_events", booking));
        assertEquals(
                404, get("/bookings/" + booking + "/meeting-record", otherStudent).statusCode());
        UUID future = slot(lecturer, "2026-10-28T02:00:00Z");
        UUID pending = id(create(future, student));
        action(pending, "confirm", lecturer);
        assertEquals(
                409,
                send("POST", "/bookings/" + pending + "/complete", lecturer, null, null)
                        .statusCode());
        assertEquals(
                409,
                send("PATCH", "/bookings/" + pending + "/meeting-record", lecturer, record, null)
                        .statusCode());
    }

    @Test
    void meetingLinkRequiresExplicitValidHttpsAndIsHiddenUntilConfirmed() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        UUID booking = id(create(slot, student));
        assertEquals(
                422, send("PATCH", "/bookings/" + booking, lecturer, Map.of(), null).statusCode());
        assertEquals(
                422,
                send(
                                "PATCH",
                                "/bookings/" + booking,
                                lecturer,
                                Map.of("meetingUrlPresent", true),
                                null)
                        .statusCode());
        for (String url :
                List.of("http://room.test", "https://user:pass@room.test", "/relative", ""))
            assertEquals(
                    422,
                    send("PATCH", "/bookings/" + booking, lecturer, Map.of("meetingUrl", url), null)
                            .statusCode());
        JsonNode pending =
                json(
                        send(
                                "PATCH",
                                "/bookings/" + booking,
                                lecturer,
                                Map.of("meetingUrl", "https://override.test/room"),
                                null),
                        200);
        assertTrue(pending.get("meetingUrl").isNull());
        assertEquals(
                "https://override.test/room",
                action(booking, "confirm", lecturer).get("meetingUrl").asString());
        Map<String, Object> clear = new HashMap<>();
        clear.put("meetingUrl", null);
        assertEquals(
                "https://private.example/room",
                json(send("PATCH", "/bookings/" + booking, lecturer, clear, null), 200)
                        .get("meetingUrl")
                        .asString());
        assertEquals(403, send("PATCH", "/bookings/" + booking, student, clear, null).statusCode());
    }

    @Test
    void existingGroupMembersAreScopedLockedRevalidatedAndPreservedOnReschedule() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z"),
                target = slot(lecturer, "2026-10-29T02:00:00Z");
        jdbc.update("update slots set capacity=2 where id in (?,?)", slot, target);
        UUID booking = book(slot, student, "PENDING");
        jdbc.update("update bookings set is_group=true where id=?", booking);
        jdbc.update(
                "insert into booking_participants(booking_id,student_id) values (?,?)",
                booking,
                otherStudent.getId());
        assertEquals(1, json(get("/bookings", otherStudent), 200).get("totalElements").asInt());
        assertEquals(
                403,
                send("POST", "/bookings/" + booking + "/cancel", otherStudent, null, null)
                        .statusCode());
        jdbc.update(
                "insert into"
                    + " schedule_entries(user_id,semester_id,title,day_of_week,start_time,end_time)"
                    + " values (?,?,'Class',3,'09:00','09:30')",
                otherStudent.getId(),
                semester.getId());
        assertEquals(
                422,
                send("POST", "/bookings/" + booking + "/confirm", lecturer, null, null)
                        .statusCode());
        jdbc.update("delete from schedule_entries where user_id=?", otherStudent.getId());
        action(booking, "confirm", lecturer);
        JsonNode replacement =
                json(
                        send(
                                "POST",
                                "/bookings/" + booking + "/reschedule",
                                student,
                                Map.of("newSlotId", target),
                                null),
                        200);
        assertTrue(replacement.get("group").asBoolean());
        assertEquals(1, replacement.get("participants").size());
        assertEquals(200, get("/bookings/" + id(replacement), otherStudent).statusCode());
    }

    @Test
    void concurrentConfirmOnSameSlotHasOneWinnerAndOneDeclinedRequest() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z"),
                first = id(create(slot, student)),
                second = id(create(slot, otherStudent));
        List<Integer> codes =
                parallel(
                        () -> send("POST", "/bookings/" + first + "/confirm", lecturer, null, null),
                        () ->
                                send(
                                        "POST",
                                        "/bookings/" + second + "/confirm",
                                        lecturer,
                                        null,
                                        null));
        assertEquals(List.of(200, 409), codes);
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=? and status='CONFIRMED'",
                        Integer.class,
                        slot));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=? and status='DECLINED'",
                        Integer.class,
                        slot));
    }

    @Test
    void concurrentConfirmAcrossLecturersSerializesStudentCommitments() throws Exception {
        UUID first = id(create(slot(lecturer, "2026-10-28T02:00:00Z"), student));
        UUID second = id(create(slot(otherLecturer, "2026-10-28T02:00:00Z"), student));
        assertEquals(
                List.of(200, 409),
                parallel(
                        () -> send("POST", "/bookings/" + first + "/confirm", lecturer, null, null),
                        () ->
                                send(
                                        "POST",
                                        "/bookings/" + second + "/confirm",
                                        otherLecturer,
                                        null,
                                        null)));
    }

    @Test
    void concurrentRetryCreatesOneBookingAndOneRequestedNotification() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        Map<String, Object> body = Map.of("slotId", slot);
        assertEquals(
                List.of(201, 201),
                parallel(
                        () -> send("POST", "/bookings", student, body, "parallel-retry"),
                        () -> send("POST", "/bookings", student, body, "parallel-retry")));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=?", Integer.class, slot));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from notifications where user_id=? and"
                                + " type='booking.pending'",
                        Integer.class,
                        lecturer.getId()));
    }

    @Test
    void concurrentCancelAndConfirmResolveToOneValidStateWithoutDeadlock() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z"), booking = id(create(slot, student));
        List<Integer> codes =
                parallel(
                        () ->
                                send(
                                        "POST",
                                        "/bookings/" + booking + "/confirm",
                                        lecturer,
                                        null,
                                        null),
                        () ->
                                send(
                                        "POST",
                                        "/bookings/" + booking + "/cancel",
                                        student,
                                        null,
                                        null));
        assertTrue(
                codes.equals(List.of(200, 200)) || codes.equals(List.of(200, 409)),
                codes.toString());
        assertEquals("CANCELLED", state(booking));
        assertEquals(
                "OPEN",
                jdbc.queryForObject(
                        "select status::text from slots where id=?", String.class, slot));
    }

    @Test
    void concurrentTimetableWriteAndConfirmationCannotBothCommitConflict() throws Exception {
        UUID booking = id(create(slot(lecturer, "2026-10-28T02:00:00Z"), student));
        Map<String, Object> course =
                Map.of(
                        "semesterId",
                        semester.getId(),
                        "title",
                        "Race class",
                        "dayOfWeek",
                        3,
                        "startTime",
                        "09:00",
                        "endTime",
                        "09:30");
        List<Integer> codes =
                parallel(
                        () ->
                                send(
                                        "POST",
                                        "/bookings/" + booking + "/confirm",
                                        lecturer,
                                        null,
                                        null),
                        () -> send("POST", "/users/me/schedule-entries", student, course, null));
        assertTrue(
                codes.equals(List.of(200, 422)) || codes.equals(List.of(201, 422)),
                codes.toString());
        int classes =
                jdbc.queryForObject(
                        "select count(*) from schedule_entries where user_id=?",
                        Integer.class,
                        student.getId());
        assertFalse(state(booking).equals("CONFIRMED") && classes > 0);
    }

    @Test
    void inactiveOwnerCannotBeConfirmedAndSuccessfulNoShowRecordMatchesAbsence() throws Exception {
        UUID booking = id(create(slot(lecturer, "2026-10-28T02:00:00Z"), student));
        jdbc.update("update users set is_active=false where id=?", student.getId());
        assertEquals(
                422,
                send("POST", "/bookings/" + booking + "/confirm", lecturer, null, null)
                        .statusCode());
        assertEquals(401, get("/bookings/" + booking, student).statusCode());
        assertEquals("PENDING", state(booking));
        UUID past = book(slot(lecturer, "2026-10-25T03:00:00Z"), otherStudent, "CONFIRMED");
        assertEquals("NO_SHOW", action(past, "no-show", lecturer).get("status").asString());
        assertFalse(
                json(
                                send(
                                        "PATCH",
                                        "/bookings/" + past + "/meeting-record",
                                        lecturer,
                                        Map.of("attended", false),
                                        null),
                                200)
                        .get("attended")
                        .asBoolean());
    }

    @Test
    void autoDeclinedRequestCannotBeResurrectedAfterWinnerCancels() throws Exception {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z"),
                winner = id(create(slot, student)),
                loser = id(create(slot, otherStudent));
        action(winner, "confirm", lecturer);
        action(winner, "cancel", student);
        assertEquals(
                "SLOT_ALREADY_CONFIRMED",
                json(send("POST", "/bookings/" + loser + "/confirm", lecturer, null, null), 409)
                        .get("error")
                        .asString());
        assertEquals("DECLINED", state(loser));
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
