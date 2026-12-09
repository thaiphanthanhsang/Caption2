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
@Import(GroupRecurringIntegrationTest.FixedTimeConfiguration.class)
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class GroupRecurringIntegrationTest {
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

    @Test
    void capacityPublishingAndRegenerationPreserveReferencedSlotMetadata() throws Exception {
        Map<String, Object> rule =
                new HashMap<>(
                        Map.of(
                                "semesterId",
                                semester.getId(),
                                "dayOfWeek",
                                3,
                                "startTime",
                                "09:00",
                                "endTime",
                                "09:30",
                                "slotLengthMinutes",
                                30,
                                "effectiveFrom",
                                "2026-10-28",
                                "effectiveTo",
                                "2026-11-04",
                                "capacity",
                                2));
        JsonNode created =
                json(
                        send(
                                "POST",
                                "/lecturers/" + lecturer.getId() + "/availability-rules",
                                lecturer,
                                rule,
                                null),
                        201);
        assertEquals(2, created.get("capacity").asInt());
        UUID first =
                jdbc.queryForObject(
                        "select id from slots where lecturer_id=? order by start_at limit 1",
                        UUID.class,
                        lecturer.getId());
        create(first, student);
        json(
                send(
                        "PATCH",
                        "/availability-rules/" + id(created),
                        lecturer,
                        Map.of("capacity", 3),
                        null),
                200);
        assertEquals(
                2,
                jdbc.queryForObject("select capacity from slots where id=?", Integer.class, first));
        assertEquals(
                3,
                jdbc.queryForObject(
                        "select max(capacity) from slots where lecturer_id=?",
                        Integer.class,
                        lecturer.getId()));
        rule.put("capacity", 51);
        assertEquals(
                400,
                send(
                                "POST",
                                "/lecturers/" + lecturer.getId() + "/availability-rules",
                                lecturer,
                                rule,
                                null)
                        .statusCode());
    }

    @Test
    void groupCreationResolvesMembersAndScopesBookingsAndMeetingLinks() throws Exception {
        UUID slot = capacitySlot(2);
        JsonNode group = group(slot, student, List.of(otherStudent.getEmail()));
        UUID id = id(group);
        assertTrue(group.get("group").asBoolean());
        assertEquals(1, group.get("participants").size());
        assertTrue(group.get("meetingUrl").isNull());
        assertEquals(200, get("/bookings/" + id, otherStudent).statusCode());
        assertEquals(1, json(get("/bookings", otherStudent), 200).get("totalElements").asInt());
        assertEquals(
                409,
                send("POST", "/bookings", otherStudent, Map.of("slotId", slot), null).statusCode());
        action(id, "confirm", lecturer);
        assertFalse(json(get("/bookings/" + id, otherStudent), 200).get("meetingUrl").isNull());
        assertEquals(
                403,
                send("POST", "/bookings/" + id + "/cancel", otherStudent, null, null).statusCode());
    }

    @Test
    void unresolvedSelfDuplicateInactiveAndCapacityAreRejected() throws Exception {
        UUID slot = capacitySlot(2);
        JsonNode unresolved =
                json(
                        send(
                                "POST",
                                "/bookings/group",
                                student,
                                Map.of(
                                        "slotId",
                                        slot,
                                        "participantEmails",
                                        List.of("missing@p11.test")),
                                null),
                        422);
        assertEquals(
                "missing@p11.test",
                unresolved.get("details").get("unresolvedEmails").get(0).asString());
        assertEquals(
                422,
                send(
                                "POST",
                                "/bookings/group",
                                student,
                                Map.of(
                                        "slotId",
                                        slot,
                                        "participantEmails",
                                        List.of(student.getEmail())),
                                null)
                        .statusCode());
        assertEquals(
                422,
                send(
                                "POST",
                                "/bookings/group",
                                student,
                                Map.of(
                                        "slotId",
                                        slot,
                                        "participantEmails",
                                        List.of(
                                                otherStudent.getEmail(),
                                                otherStudent.getEmail().toUpperCase())),
                                null)
                        .statusCode());
        User extra = account(UserRole.STUDENT, "Extra");
        assertEquals(
                409,
                send(
                                "POST",
                                "/bookings/group",
                                student,
                                Map.of(
                                        "slotId",
                                        slot,
                                        "participantEmails",
                                        List.of(otherStudent.getEmail(), extra.getEmail())),
                                null)
                        .statusCode());
        jdbc.update("update users set is_active=false where id=?", extra.getId());
        assertEquals(
                422,
                send(
                                "POST",
                                "/bookings/group",
                                student,
                                Map.of(
                                        "slotId",
                                        slot,
                                        "participantEmails",
                                        List.of(extra.getEmail())),
                                null)
                        .statusCode());
    }

    @Test
    void groupCreateRetryDoesNotDuplicateParticipantsEventsOrNotification() throws Exception {
        UUID slot = capacitySlot(3);
        Map<String, Object> body =
                Map.of("slotId", slot, "participantEmails", List.of(otherStudent.getEmail()));
        JsonNode first = json(send("POST", "/bookings/group", student, body, "p11-group-key"), 201);
        assertEquals(
                id(first),
                id(json(send("POST", "/bookings/group", student, body, "p11-group-key"), 201)));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from booking_participants where booking_id=?",
                        Integer.class,
                        id(first)));
        assertEquals(1, count("booking_events", id(first)));
    }

    @Test
    void conflictingAdditionalStudentRollsBackGroupRequest() throws Exception {
        UUID slot = capacitySlot(2);
        teaching(otherStudent);
        assertEquals(
                422,
                send(
                                "POST",
                                "/bookings/group",
                                student,
                                Map.of(
                                        "slotId",
                                        slot,
                                        "participantEmails",
                                        List.of(otherStudent.getEmail())),
                                null)
                        .statusCode());
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=?", Integer.class, slot));
    }

    @Test
    void twoGroupsWithSharedMemberCannotBothConfirmOverlappingSlots() throws Exception {
        User shared = account(UserRole.STUDENT, "Shared");
        UUID first = capacitySlot(2), second = slot(otherLecturer, "2026-10-28T02:00:00Z");
        jdbc.update("update slots set capacity=2 where id=?", second);
        UUID one = id(group(first, student, List.of(shared.getEmail()))),
                two = id(group(second, otherStudent, List.of(shared.getEmail())));
        assertEquals(
                List.of(200, 409),
                parallel(
                        () -> send("POST", "/bookings/" + one + "/confirm", lecturer, null, null),
                        () ->
                                send(
                                        "POST",
                                        "/bookings/" + two + "/confirm",
                                        otherLecturer,
                                        null,
                                        null)));
    }

    @Test
    void memberCanAddAnotherStudentToConfirmedGroupAndRetryIsHarmless() throws Exception {
        UUID booking = id(group(capacitySlot(3), student, List.of(otherStudent.getEmail())));
        action(booking, "confirm", lecturer);
        User extra = account(UserRole.STUDENT, "Extra");
        JsonNode result =
                json(
                        send(
                                "POST",
                                "/bookings/" + booking + "/participants",
                                otherStudent,
                                Map.of("email", extra.getEmail()),
                                null),
                        200);
        assertEquals(2, result.get("participants").size());
        json(
                send(
                        "POST",
                        "/bookings/" + booking + "/participants",
                        otherStudent,
                        Map.of("email", extra.getEmail()),
                        null),
                200);
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from booking_events where booking_id=? and"
                                + " action='PARTICIPANT_ADDED'",
                        Integer.class,
                        booking));
        assertEquals(200, get("/bookings/" + booking, extra).statusCode());
    }

    @Test
    void parallelMemberAddsRespectCapacityAndCurrentMembership() throws Exception {
        UUID booking = id(group(capacitySlot(3), student, List.of(otherStudent.getEmail())));
        User a = account(UserRole.STUDENT, "A"), b = account(UserRole.STUDENT, "B");
        assertEquals(
                List.of(200, 409),
                parallel(
                        () ->
                                send(
                                        "POST",
                                        "/bookings/" + booking + "/participants",
                                        student,
                                        Map.of("email", a.getEmail()),
                                        null),
                        () ->
                                send(
                                        "POST",
                                        "/bookings/" + booking + "/participants",
                                        student,
                                        Map.of("email", b.getEmail()),
                                        null)));
        assertEquals(
                2,
                jdbc.queryForObject(
                        "select count(*) from booking_participants where booking_id=?",
                        Integer.class,
                        booking));
    }

    @Test
    void leavingAndAdminRemovalRespectOwnershipPrivacyAndReceipt() throws Exception {
        UUID booking = id(group(capacitySlot(3), student, List.of(otherStudent.getEmail())));
        action(booking, "confirm", lecturer);
        assertEquals(
                422,
                send(
                                "DELETE",
                                "/bookings/" + booking + "/participants/" + student.getId(),
                                student,
                                null,
                                null)
                        .statusCode());
        assertEquals(
                204,
                send(
                                "DELETE",
                                "/bookings/" + booking + "/participants/" + otherStudent.getId(),
                                admin,
                                null,
                                null)
                        .statusCode());
        assertEquals(404, get("/bookings/" + booking, otherStudent).statusCode());
        assertEquals(
                204,
                send(
                                "DELETE",
                                "/bookings/" + booking + "/participants/" + otherStudent.getId(),
                                otherStudent,
                                null,
                                null)
                        .statusCode());
        JsonNode notification =
                json(get("/notifications", otherStudent), 200).get("content").get(0);
        assertTrue(notification.get("bookingId").isNull());
        UUID delivery =
                jdbc.queryForObject(
                        "select d.id from notification_deliveries d join notifications n on"
                                + " n.id=d.notification_id where n.user_id=? and"
                                + " n.type='booking.cancelled'",
                        UUID.class,
                        otherStudent.getId());
        var prepared = preparation.prepare(deliveries.findById(delivery).orElseThrow());
        assertNull(prepared.getSkipReason());
        assertTrue(prepared.getText().contains("/dashboard/bookings"));
    }

    @Test
    void addingChecksPublicationAndPersonalConflictsWithoutChangingConfirmedBooking()
            throws Exception {
        UUID slot = capacitySlot(3),
                booking = id(group(slot, student, List.of(otherStudent.getEmail())));
        action(booking, "confirm", lecturer);
        User extra = account(UserRole.STUDENT, "Extra");
        jdbc.update("update slots set published=false where id=?", slot);
        assertEquals(
                409,
                send(
                                "POST",
                                "/bookings/" + booking + "/participants",
                                student,
                                Map.of("email", extra.getEmail()),
                                null)
                        .statusCode());
        jdbc.update("update slots set published=true where id=?", slot);
        teaching(extra);
        assertEquals(
                422,
                send(
                                "POST",
                                "/bookings/" + booking + "/participants",
                                student,
                                Map.of("email", extra.getEmail()),
                                null)
                        .statusCode());
        assertEquals("CONFIRMED", state(booking));
    }

    @Test
    void recurringCreatesOnlyRealSlotsAndHasPrivateIdempotentSnapshot() throws Exception {
        recurringSlots();
        Map<String, Object> body = pattern();
        JsonNode created =
                json(send("POST", "/bookings/recurring", student, body, "p11-recurring"), 201);
        assertEquals(2, created.get("occurrences").size());
        assertFalse(created.get("skipped").isEmpty());
        for (JsonNode occurrence : created.get("occurrences"))
            assertEquals("PENDING", occurrence.get("status").asString());
        assertEquals(
                id(created),
                id(json(send("POST", "/bookings/recurring", student, body, "p11-recurring"), 201)));
        assertEquals(1, json(get("/bookings/recurring", student), 200).size());
        assertEquals(404, get("/bookings/recurring/" + id(created), otherStudent).statusCode());
        assertEquals(200, get("/bookings/recurring/" + id(created), admin).statusCode());
        assertEquals(409, send("POST", "/bookings/recurring", student, body, null).statusCode());
    }

    @Test
    void recurringSkipsBlockedLecturerWeekButStudentConflictRollsBackAll() throws Exception {
        recurringSlots();
        jdbc.update(
                "insert into"
                    + " availability_exceptions(lecturer_id,exception_date,type,start_time,end_time)"
                    + " values (?,'2026-11-04','BLOCK','09:00','09:30')",
                lecturer.getId());
        JsonNode created = json(send("POST", "/bookings/recurring", student, pattern(), null), 201);
        assertEquals(1, created.get("occurrences").size());
        teaching(otherStudent);
        assertEquals(
                422,
                send("POST", "/bookings/recurring", otherStudent, pattern(), null).statusCode());
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from recurring_bookings where student_id=?",
                        Integer.class,
                        otherStudent.getId()));
    }

    @Test
    void recurringCancelPreservesPastAndCancelsFutureOccurrencesOnly() throws Exception {
        recurringSlots();
        JsonNode created = json(send("POST", "/bookings/recurring", student, pattern(), null), 201);
        clock.current = Instant.parse("2026-10-28T03:00:00Z");
        assertEquals(
                204,
                send("DELETE", "/bookings/recurring/" + id(created), student, null, null)
                        .statusCode());
        JsonNode detail = json(get("/bookings/recurring/" + id(created), student), 200);
        assertEquals("CANCELLED", detail.get("status").asString());
        assertEquals("PENDING", detail.get("occurrences").get(0).get("status").asString());
        assertEquals("CANCELLED", detail.get("occurrences").get(1).get("status").asString());
        assertEquals(
                204,
                send("DELETE", "/bookings/recurring/" + id(created), student, null, null)
                        .statusCode());
    }

    @Test
    void recurringNoticeFailureIsAtomicAndAdminNeedsReason() throws Exception {
        recurringSlots();
        JsonNode created = json(send("POST", "/bookings/recurring", student, pattern(), null), 201);
        clock.current = Instant.parse("2026-10-27T12:00:00Z");
        assertEquals(
                422,
                send("DELETE", "/bookings/recurring/" + id(created), student, null, null)
                        .statusCode());
        assertEquals(
                422,
                send("DELETE", "/bookings/recurring/" + id(created), admin, null, null)
                        .statusCode());
        assertEquals(
                "ACTIVE",
                json(get("/bookings/recurring/" + id(created), student), 200)
                        .get("status")
                        .asString());
        assertEquals(
                204,
                send(
                                "DELETE",
                                "/bookings/recurring/" + id(created) + "?reason=Support",
                                admin,
                                null,
                                null)
                        .statusCode());
    }

    @Test
    void recurringRejectsInvalidPatternsAndEmptyCalendar() throws Exception {
        assertEquals(
                422, send("POST", "/bookings/recurring", student, pattern(), null).statusCode());
        Map<String, Object> invalid = new HashMap<>(pattern());
        invalid.put("endTime", "08:00");
        assertEquals(422, send("POST", "/bookings/recurring", student, invalid, null).statusCode());
        invalid.put("dayOfWeek", 0);
        assertEquals(400, send("POST", "/bookings/recurring", student, invalid, null).statusCode());
    }

    @Test
    void failureCreatingSecondOccurrenceRollsBackParentBookingsAndIdempotency() throws Exception {
        List<UUID> slots = recurringSlots();
        jdbc.execute(
                "create function p11_fail_occurrence() returns trigger language plpgsql as $$ begin"
                        + " if new.slot_id='"
                        + slots.get(1)
                        + "'::uuid then raise exception 'fixture'; end if; return new; end $$");
        jdbc.execute(
                "create trigger p11_fail_occurrence before insert on bookings for each row execute"
                        + " function p11_fail_occurrence()");
        try {
            assertEquals(
                    500,
                    send("POST", "/bookings/recurring", student, pattern(), "rollback-recurring")
                            .statusCode());
        } finally {
            jdbc.execute("drop trigger p11_fail_occurrence on bookings");
            jdbc.execute("drop function p11_fail_occurrence()");
        }
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from recurring_bookings where student_id=?",
                        Integer.class,
                        student.getId()));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from bookings where student_id=?",
                        Integer.class,
                        student.getId()));
        json(send("POST", "/bookings/recurring", student, pattern(), "rollback-recurring"), 201);
    }

    @Test
    void occurrenceRescheduleKeepsParentAndSeriesCancellationFindsReplacement() throws Exception {
        recurringSlots();
        JsonNode created = json(send("POST", "/bookings/recurring", student, pattern(), null), 201);
        UUID occurrence = id(created.get("occurrences").get(0)),
                target = slot(lecturer, "2026-10-29T02:00:00Z");
        JsonNode replacement =
                json(
                        send(
                                "POST",
                                "/bookings/" + occurrence + "/reschedule",
                                student,
                                Map.of("newSlotId", target),
                                null),
                        200);
        assertEquals(
                id(created),
                jdbc.queryForObject(
                        "select recurring_booking_id from bookings where id=?",
                        UUID.class,
                        id(replacement)));
        assertEquals(
                204,
                send("DELETE", "/bookings/recurring/" + id(created), student, null, null)
                        .statusCode());
        assertEquals("CANCELLED", state(id(replacement)));
    }

    @Test
    void confirmedMemberAdditionAndPersonalTimetableWriteHaveOnlyOneWinner() throws Exception {
        UUID booking = id(group(capacitySlot(3), student, List.of(otherStudent.getEmail())));
        action(booking, "confirm", lecturer);
        User extra = account(UserRole.STUDENT, "Extra");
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
                                        "/bookings/" + booking + "/participants",
                                        student,
                                        Map.of("email", extra.getEmail()),
                                        null),
                        () -> send("POST", "/users/me/schedule-entries", extra, course, null));
        assertTrue(
                codes.equals(List.of(200, 422)) || codes.equals(List.of(201, 422)),
                codes.toString());
    }

    @Test
    void cancelFailureOnSecondOccurrenceRestoresParentAndEveryBooking() throws Exception {
        List<UUID> slots = recurringSlots();
        JsonNode created = json(send("POST", "/bookings/recurring", student, pattern(), null), 201);
        jdbc.execute(
                "create function p11_fail_cancel() returns trigger language plpgsql as $$ begin if"
                        + " new.slot_id='"
                        + slots.get(1)
                        + "'::uuid and new.status='CANCELLED' then raise exception 'fixture'; end"
                        + " if; return new; end $$");
        jdbc.execute(
                "create trigger p11_fail_cancel before update on bookings for each row execute"
                        + " function p11_fail_cancel()");
        try {
            assertEquals(
                    500,
                    send("DELETE", "/bookings/recurring/" + id(created), student, null, null)
                            .statusCode());
        } finally {
            jdbc.execute("drop trigger p11_fail_cancel on bookings");
            jdbc.execute("drop function p11_fail_cancel()");
        }
        JsonNode detail = json(get("/bookings/recurring/" + id(created), student), 200);
        assertEquals("ACTIVE", detail.get("status").asString());
        for (JsonNode occurrence : detail.get("occurrences"))
            assertEquals("PENDING", occurrence.get("status").asString());
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from notifications where user_id=? and"
                                + " type='booking.cancelled'",
                        Integer.class,
                        lecturer.getId()));
    }

    private UUID capacitySlot(int capacity) {
        UUID slot = slot(lecturer, "2026-10-28T02:00:00Z");
        jdbc.update("update slots set capacity=? where id=?", capacity, slot);
        return slot;
    }

    private JsonNode group(UUID slot, User owner, List<String> members) throws Exception {
        return json(
                send(
                        "POST",
                        "/bookings/group",
                        owner,
                        Map.of("slotId", slot, "participantEmails", members),
                        null),
                201);
    }

    private Map<String, Object> pattern() {
        return Map.of(
                "lecturerId",
                lecturer.getId(),
                "semesterId",
                semester.getId(),
                "dayOfWeek",
                3,
                "startTime",
                "09:00",
                "endTime",
                "09:30");
    }

    private List<UUID> recurringSlots() {
        return List.of(
                slot(lecturer, "2026-10-28T02:00:00Z"), slot(lecturer, "2026-11-04T02:00:00Z"));
    }

    private void teaching(User user) {
        jdbc.update(
                "insert into"
                    + " schedule_entries(user_id,semester_id,title,day_of_week,start_time,end_time,source)"
                    + " values (?,?,'Class',3,'09:00','09:30','MANUAL')",
                user.getId(),
                semester.getId());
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
