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
@Import(WaitlistIntegrationTest.FixedTimeConfiguration.class)
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class WaitlistIntegrationTest {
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

    @BeforeEach
    void setup() {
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
    void joinOwnListPrivacyAndInstructorQueues() throws Exception {
        UUID slot = occupied();
        UUID first = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        UUID second = join(slot, otherStudent);
        JsonNode own = json(get("/waitlist/me", student), 200);
        assertEquals(1, own.size());
        assertEquals(first.toString(), own.get(0).get("id").asString());
        assertEquals(1, own.get(0).get("position").asInt());
        assertFalse(own.get(0).has("studentEmail"));
        assertEquals(403, get("/slots/" + slot + "/waitlist", student).statusCode());
        assertEquals(403, get("/slots/" + slot + "/waitlist", otherLecturer).statusCode());
        assertEquals(
                404, send("DELETE", "/waitlist/" + first, otherStudent, null, null).statusCode());
        JsonNode queue = json(get("/slots/" + slot + "/waitlist", lecturer), 200);
        assertEquals(2, queue.size());
        assertEquals(student.getEmail(), queue.get(0).get("studentEmail").asString());
        assertEquals(second.toString(), queue.get(1).get("id").asString());
        assertEquals(2, json(get("/slots/" + slot + "/waitlist", admin), 200).size());
        assertEquals(403, get("/waitlist/me", lecturer).statusCode());
    }

    @Test
    void joinRejectsFreeDuplicateUnpublishedClosedPastAndWrongRole() throws Exception {
        UUID free = slot(lecturer, "2026-10-29T02:00:00Z");
        assertError(
                send("POST", "/slots/" + free + "/waitlist", student, null, null),
                409,
                "WAITLIST_SLOT_NOT_CONTENDED");
        UUID full = occupied();
        join(full, student);
        assertError(
                send("POST", "/slots/" + full + "/waitlist", student, null, null),
                409,
                "ALREADY_WAITLISTED");
        assertEquals(
                403, send("POST", "/slots/" + full + "/waitlist", admin, null, null).statusCode());
        jdbc.update("update slots set published=false where id=?", full);
        assertEquals(
                409,
                send("POST", "/slots/" + full + "/waitlist", otherStudent, null, null)
                        .statusCode());
        jdbc.update("update slots set published=true,status='CLOSED' where id=?", full);
        assertEquals(
                409,
                send("POST", "/slots/" + full + "/waitlist", otherStudent, null, null)
                        .statusCode());
        clock.current = Instant.parse("2026-10-29T00:00:00Z");
        assertEquals(
                409,
                send("POST", "/slots/" + free + "/waitlist", otherStudent, null, null)
                        .statusCode());
    }

    @Test
    void activeBookingAndPersonalAndTeachingConflictsCannotJoin() throws Exception {
        UUID slot = occupied();
        assertError(
                send("POST", "/slots/" + slot + "/waitlist", winner, null, null),
                409,
                "DUPLICATE_BOOKING_REQUEST");
        teaching(student);
        assertEquals(
                422,
                send("POST", "/slots/" + slot + "/waitlist", student, null, null).statusCode());
        teaching(lecturer);
        assertEquals(
                409,
                send("POST", "/slots/" + slot + "/waitlist", otherStudent, null, null)
                        .statusCode());
    }

    @Test
    void confirmedCommitmentOnOtherLecturerAlsoPreventsJoin() throws Exception {
        UUID slot = occupied();
        book(slot(otherLecturer, "2026-10-28T02:00:00Z"), student, "CONFIRMED");
        assertEquals(
                422,
                send("POST", "/slots/" + slot + "/waitlist", student, null, null).statusCode());
    }

    @Test
    void fullDetailAdvertisesOnlyActualJoinEligibility() throws Exception {
        UUID slot = occupied();
        assertTrue(json(get("/slots/" + slot, student), 200).get("waitlistAvailable").asBoolean());
        teaching(student);
        assertFalse(json(get("/slots/" + slot, student), 200).get("waitlistAvailable").asBoolean());
    }

    @Test
    void leaveIsIdempotentAndRejoinPreservesUuidAndAudit() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        assertEquals(204, send("DELETE", "/waitlist/" + entry, student, null, null).statusCode());
        assertEquals(204, send("DELETE", "/waitlist/" + entry, student, null, null).statusCode());
        clock.current = NOW.plusSeconds(10);
        assertEquals(entry, join(slot, student));
        assertEquals(3, eventCount(entry));
        assertEquals(
                NOW.plusSeconds(10),
                jdbc.queryForObject(
                                "select requested_at from waitlist_entries where id=?",
                                java.sql.Timestamp.class,
                                entry)
                        .toInstant());
    }

    @Test
    void aggregateIsScopedBoundedAndCarriesPilotLabel() throws Exception {
        UUID slot = occupied();
        join(slot, student);
        JsonNode groups =
                json(
                        get("/lecturers/me/slot-waitlist?semesterId=" + semester.getId(), lecturer),
                        200);
        assertEquals(1, groups.size());
        assertEquals("ACTIVE_POLICY", groups.get(0).get("rankingMode").asString());
        assertEquals(
                1,
                json(get("/lecturers/" + lecturer.getId() + "/slot-waitlist", admin), 200).size());
        assertEquals(
                403,
                get("/lecturers/" + lecturer.getId() + "/slot-waitlist", otherLecturer)
                        .statusCode());
        assertEquals(
                400, get("/lecturers/me/slot-waitlist?from=2026-10-26", lecturer).statusCode());
        assertEquals(
                400,
                get("/lecturers/me/slot-waitlist?from=2026-10-01&to=2026-11-01", lecturer)
                        .statusCode());
    }

    @Test
    void fifoOffersReserveSlotNotifyAndDoNotExtendOnRetry() throws Exception {
        UUID slot = occupied(), first = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        join(slot, otherStudent);
        release(slot);
        JsonNode offer = offer(slot);
        assertEquals(first, id(offer));
        assertEquals(1, offer.get("offerVersion").asLong());
        String deadline = offer.get("offerExpiresAt").asString();
        clock.current = clock.current.plusSeconds(30);
        assertEquals(deadline, offer(slot).get("offerExpiresAt").asString());
        assertEquals(1, notificationCount(student, "waitlist.offered"));
        assertEquals(
                409,
                send("POST", "/bookings", otherStudent, Map.of("slotId", slot), null).statusCode());
        assertEquals(
                409, send("POST", "/bookings", student, Map.of("slotId", slot), null).statusCode());
        assertEquals(
                403,
                send("POST", "/slots/" + slot + "/waitlist/offer-next", otherLecturer, null, null)
                        .statusCode());
    }

    @Test
    void skipCandidateWhoBecomesBusyAndIgnoreInactiveCandidate() throws Exception {
        UUID slot = occupied(), first = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        UUID second = join(slot, otherStudent);
        teaching(student);
        release(slot);
        assertEquals(second, id(offer(slot)));
        assertEquals("WAITING", waitState(first));
    }

    @Test
    void inactiveStudentDoesNotReceiveNewOffer() throws Exception {
        UUID slot = occupied(), first = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        UUID second = join(slot, otherStudent);
        jdbc.update("update users set is_active=false where id=?", student.getId());
        release(slot);
        assertEquals(second, id(offer(slot)));
        assertEquals("WAITING", waitState(first));
    }

    @Test
    void acceptCreatesConfirmedBookingAndRetryReplaysSameBooking() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        offer(slot);
        JsonNode booking = json(reply(entry, "accept", student, 1), 200);
        assertEquals("CONFIRMED", booking.get("status").asString());
        assertEquals("FULFILLED", waitState(entry));
        assertEquals(id(booking), id(json(reply(entry, "accept", student, 1), 200)));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=? and status='CONFIRMED'",
                        Integer.class,
                        slot));
        assertEquals(
                "FULL",
                jdbc.queryForObject(
                        "select status::text from slots where id=?", String.class, slot));
        assertEquals(1, notificationCount(student, "booking.confirmed"));
        assertEquals(3, eventCount(entry));
        assertError(
                send("POST", "/slots/" + slot + "/waitlist", student, null, null),
                409,
                "INVALID_WAITLIST_TRANSITION");
    }

    @Test
    void acceptanceAutoDeclinesExistingPendingRequestsAtomically() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        UUID pending = id(create(slot, otherStudent));
        offer(slot);
        json(reply(entry, "accept", student, 1), 200);
        assertEquals("DECLINED", state(pending));
        assertEquals(1, notificationCount(otherStudent, "booking.declined"));
    }

    @Test
    void declineAndLeaveReleaseHoldForNextCandidate() throws Exception {
        UUID slot = occupied(), first = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        UUID second = join(slot, otherStudent);
        release(slot);
        offer(slot);
        json(reply(first, "decline", student, 1), 200);
        json(reply(first, "decline", student, 1), 200);
        assertEquals(second, id(offer(slot)));
        assertEquals(
                204, send("DELETE", "/waitlist/" + second, otherStudent, null, null).statusCode());
        assertEquals(
                204,
                send("POST", "/slots/" + slot + "/waitlist/offer-next", lecturer, null, null)
                        .statusCode());
        assertEquals("PENDING", create(slot, winner).get("status").asString());
    }

    @Test
    void expiredGetDoesNotMutateButAcceptCommitsExpiryAtBoundary() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        JsonNode offered = offer(slot);
        clock.current = Instant.parse(offered.get("offerExpiresAt").asString());
        JsonNode own = json(get("/waitlist/me", student), 200).get(0);
        assertTrue(own.get("offerExpired").asBoolean());
        assertEquals("OFFERED", waitState(entry));
        assertEquals(2, eventCount(entry));
        assertError(reply(entry, "accept", student, 1), 409, "OFFER_EXPIRED");
        assertEquals("EXPIRED", waitState(entry));
        assertEquals(3, eventCount(entry));
        assertEquals(1, notificationCount(student, "waitlist.expired"));
        assertError(reply(entry, "accept", student, 1), 409, "OFFER_EXPIRED");
        assertEquals(3, eventCount(entry));
    }

    @Test
    void expiredDeclineAlsoCommitsExpiry() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        JsonNode offered = offer(slot);
        clock.current = Instant.parse(offered.get("offerExpiresAt").asString());
        assertError(reply(entry, "decline", student, 1), 409, "OFFER_EXPIRED");
        assertEquals("EXPIRED", waitState(entry));
    }

    @Test
    void expiryWorkerReleasesPartialUniqueIndexBeforeNextOffer() throws Exception {
        UUID slot = occupied(), first = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        UUID second = join(slot, otherStudent);
        release(slot);
        JsonNode offered = offer(slot);
        clock.current = Instant.parse(offered.get("offerExpiresAt").asString());
        assertTrue(waitlists.expiryCandidates().contains(first));
        waitlists.expireDue(first);
        waitlists.expireDue(first);
        assertEquals("EXPIRED", waitState(first));
        assertTrue(waitlists.offerCandidates().contains(slot));
        assertEquals(second, id(offer(slot)));
        assertEquals(1, notificationCount(student, "waitlist.expired"));
    }

    @Test
    void manualDispatchAlsoExpiresOldOfferBeforeOfferingNext() throws Exception {
        UUID slot = occupied(), first = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        UUID second = join(slot, otherStudent);
        release(slot);
        JsonNode offered = offer(slot);
        clock.current = Instant.parse(offered.get("offerExpiresAt").asString());
        assertEquals(second, id(offer(slot)));
        assertEquals("EXPIRED", waitState(first));
    }

    @Test
    void staleVersionCannotAcceptOrDeclineRejoinedNewOffer() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        join(slot, otherStudent);
        release(slot);
        offer(slot);
        json(reply(entry, "decline", student, 1), 200);
        clock.current = NOW.plusSeconds(10);
        assertEquals(entry, join(slot, student));
        teaching(otherStudent);
        assertEquals(2, offer(slot).get("offerVersion").asLong());
        assertError(reply(entry, "accept", student, 1), 409, "WAITLIST_OFFER_CHANGED");
        assertError(reply(entry, "decline", student, 1), 409, "WAITLIST_OFFER_CHANGED");
        assertEquals("OFFERED", waitState(entry));
        assertEquals(
                400,
                send("POST", "/waitlist/" + entry + "/accept", student, Map.of(), null)
                        .statusCode());
        json(reply(entry, "accept", student, 2), 200);
    }

    @Test
    void acceptRechecksPublicationAndCurrentStudentTimetable() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        offer(slot);
        jdbc.update("update slots set published=false where id=?", slot);
        assertEquals(409, reply(entry, "accept", student, 1).statusCode());
        assertEquals("OFFERED", waitState(entry));
        jdbc.update("update slots set published=true where id=?", slot);
        teaching(student);
        assertEquals(422, reply(entry, "accept", student, 1).statusCode());
        assertEquals("OFFERED", waitState(entry));
    }

    @Test
    void queueCapIsSerializedAcrossParallelJoins() throws Exception {
        UUID slot = occupied();
        settings.setMaxActivePerSlot(1);
        assertEquals(
                List.of(201, 422),
                parallel(
                        () -> send("POST", "/slots/" + slot + "/waitlist", student, null, null),
                        () ->
                                send(
                                        "POST",
                                        "/slots/" + slot + "/waitlist",
                                        otherStudent,
                                        null,
                                        null)));
    }

    @Test
    void parallelDoubleAcceptCreatesOnlyOneBooking() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        offer(slot);
        assertEquals(
                List.of(200, 200),
                parallel(
                        () -> reply(entry, "accept", student, 1),
                        () -> reply(entry, "accept", student, 1)));
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=? and status='CONFIRMED'",
                        Integer.class,
                        slot));
        assertEquals(3, eventCount(entry));
    }

    @Test
    void acceptAndDeclineHaveSingleWinner() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        offer(slot);
        assertEquals(
                List.of(200, 409),
                parallel(
                        () -> reply(entry, "accept", student, 1),
                        () -> reply(entry, "decline", student, 1)));
        assertTrue(List.of("FULFILLED", "CANCELLED").contains(waitState(entry)));
        assertEquals(3, eventCount(entry));
    }

    @Test
    void parallelIssuersReturnSameOfferWithoutDuplicateEvent() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        assertEquals(
                List.of(200, 200),
                parallel(
                        () ->
                                send(
                                        "POST",
                                        "/slots/" + slot + "/waitlist/offer-next",
                                        lecturer,
                                        null,
                                        null),
                        () ->
                                send(
                                        "POST",
                                        "/slots/" + slot + "/waitlist/offer-next",
                                        admin,
                                        null,
                                        null)));
        assertEquals(2, eventCount(entry));
        assertEquals(1, notificationCount(student, "waitlist.offered"));
    }

    @Test
    void confirmAndOfferSerializeOnSameSlot() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        UUID pending = id(create(slot, otherStudent));
        List<Integer> codes =
                parallel(
                        () ->
                                send(
                                        "POST",
                                        "/slots/" + slot + "/waitlist/offer-next",
                                        lecturer,
                                        null,
                                        null),
                        () ->
                                send(
                                        "POST",
                                        "/bookings/" + pending + "/confirm",
                                        lecturer,
                                        null,
                                        null));
        assertTrue(
                codes.equals(List.of(200, 409)) || codes.equals(List.of(200, 204)),
                codes.toString());
        assertFalse(waitState(entry).equals("OFFERED") && state(pending).equals("CONFIRMED"));
    }

    @Test
    void expiredAcceptAndWorkerDoNotProduceDuplicateExpiry() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        JsonNode offered = offer(slot);
        clock.current = Instant.parse(offered.get("offerExpiresAt").asString());
        java.util.concurrent.ExecutorService pool =
                java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            var expiry = pool.submit(() -> waitlists.expireDue(entry));
            var acceptance = pool.submit(() -> reply(entry, "accept", student, 1));
            expiry.get(25, java.util.concurrent.TimeUnit.SECONDS);
            assertEquals(
                    409, acceptance.get(25, java.util.concurrent.TimeUnit.SECONDS).statusCode());
        } finally {
            pool.shutdownNow();
        }
        assertEquals("EXPIRED", waitState(entry));
        assertEquals(3, eventCount(entry));
        assertEquals(1, notificationCount(student, "waitlist.expired"));
    }

    @Test
    void acceptanceFailureRollsBackBookingDeclinesAuditAndOutbox() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        UUID pending = id(create(slot, otherStudent));
        offer(slot);
        jdbc.execute(
                "create function p9_reject_accept() returns trigger language plpgsql as $$ begin if"
                    + " new.action='ACCEPTED' then raise exception 'fixture'; end if; return new;"
                    + " end $$");
        jdbc.execute(
                "create trigger p9_reject_accept before insert on waitlist_events for each row"
                        + " execute function p9_reject_accept()");
        try {
            assertEquals(500, reply(entry, "accept", student, 1).statusCode());
        } finally {
            jdbc.execute("drop trigger p9_reject_accept on waitlist_events");
            jdbc.execute("drop function p9_reject_accept()");
        }
        assertEquals("OFFERED", waitState(entry));
        assertEquals("PENDING", state(pending));
        assertEquals(2, eventCount(entry));
        assertEquals(0, notificationCount(student, "booking.confirmed"));
        assertEquals(0, notificationCount(otherStudent, "booking.declined"));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from bookings where slot_id=? and status='CONFIRMED'",
                        Integer.class,
                        slot));
        json(reply(entry, "accept", student, 1), 200);
    }

    @Test
    void schedulerRotatesSlotsWithIneligibleCandidates() throws Exception {
        UUID first = occupied(), entry = join(first, student);
        release(first);
        teaching(student);
        UUID second = slot(lecturer, "2026-10-29T02:00:00Z");
        jdbc.update("update slots set status='FULL' where id=?", second);
        join(second, otherStudent);
        jdbc.update("update slots set status='OPEN' where id=?", second);
        settings.setBatchSize(1);
        assertEquals(List.of(first), waitlists.offerCandidates());
        waitlists.offerNextSystem(first);
        assertEquals("WAITING", waitState(entry));
        assertEquals(List.of(second), waitlists.offerCandidates());
        waitlists.offerNextSystem(second);
        assertEquals(
                "OFFERED",
                json(get("/waitlist/me", otherStudent), 200).get(0).get("status").asString());
    }

    @Test
    void deadlineNeverExtendsPastSlotStart() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        clock.current = Instant.parse("2026-10-28T01:55:00Z");
        assertEquals("2026-10-28T02:00:00Z", offer(slot).get("offerExpiresAt").asString());
    }

    @Test
    void weeklyWaitlistOptInShowsFullEligibleSlotsWithoutChangingDefaultFeed() throws Exception {
        UUID slot = occupied();
        String path = "/lecturers/" + lecturer.getId() + "/slots?from=2026-10-26&to=2026-11-01";
        assertEquals(0, json(get(path, student), 200).size());
        JsonNode rows = json(get(path + "&includeWaitlist=true", student), 200);
        assertEquals(1, rows.size());
        assertEquals(slot.toString(), rows.get(0).get("id").asString());
        assertFalse(rows.get(0).get("available").asBoolean());
        assertTrue(rows.get(0).get("waitlistAvailable").asBoolean());
        teaching(student);
        assertEquals(0, json(get(path + "&includeWaitlist=true", student), 200).size());
    }

    @Test
    void fifoTieUsesUuidAndQueuePositionMatchesSelectedCandidate() throws Exception {
        UUID slot = occupied(), first = join(slot, student), second = join(slot, otherStudent);
        JsonNode queue = json(get("/slots/" + slot + "/waitlist", lecturer), 200);
        UUID expected = first.toString().compareTo(second.toString()) < 0 ? first : second;
        assertEquals(expected.toString(), queue.get(0).get("id").asString());
        assertEquals(1, queue.get(0).get("position").asInt());
        release(slot);
        assertEquals(expected, id(offer(slot)));
    }

    @Test
    void groupCommitmentPreventsJoinAndBatchSelectionSkipsNewlyBusyMember() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        UUID second = join(slot, otherStudent);
        // The occupied slot's winner cannot own a simultaneous second appointment (V19).
        UUID groupSlot = slot(otherLecturer, "2026-10-28T02:00:00Z");
        jdbc.update("update slots set capacity=2 where id=?", groupSlot);
        UUID group = book(groupSlot, account(UserRole.STUDENT, "Group owner"), "CONFIRMED");
        jdbc.update("update bookings set is_group=true where id=?", group);
        jdbc.update(
                "insert into booking_participants(booking_id,student_id) values (?,?)",
                group,
                student.getId());
        release(slot);
        assertEquals(second, id(offer(slot)));
        assertEquals("WAITING", waitState(entry));
        send("DELETE", "/waitlist/" + entry, student, null, null);
        assertEquals(
                422,
                send("POST", "/slots/" + slot + "/waitlist", student, null, null).statusCode());
    }

    @Test
    void currentSourceAndTeachingStillApplyToAcceptance() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        offer(slot);
        teaching(lecturer);
        assertEquals(409, reply(entry, "accept", student, 1).statusCode());
        jdbc.update("delete from schedule_entries where user_id=?", lecturer.getId());
        UUID source = UUID.randomUUID();
        jdbc.update(
                "insert into"
                    + " availability_exceptions(id,lecturer_id,exception_date,start_time,end_time,type)"
                    + " values (?,?,'2026-10-28','10:00','10:30','ADD')",
                source,
                lecturer.getId());
        jdbc.update("update slots set exception_id=? where id=?", source, slot);
        assertEquals(409, reply(entry, "accept", student, 1).statusCode());
        assertEquals("OFFERED", waitState(entry));
    }

    @Test
    void oldOfferMailIsSkippedAfterSameEntryReceivesNewVersion() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        clock.current = NOW.plusSeconds(1);
        join(slot, otherStudent);
        release(slot);
        offer(slot);
        UUID oldDelivery =
                jdbc.queryForObject(
                        "select d.id from notification_deliveries d join notifications n on"
                                + " n.id=d.notification_id where n.user_id=? and"
                                + " n.type='waitlist.offered'",
                        UUID.class,
                        student.getId());
        assertNull(
                preparation
                        .prepare(deliveries.findById(oldDelivery).orElseThrow())
                        .getSkipReason());
        json(reply(entry, "decline", student, 1), 200);
        clock.current = NOW.plusSeconds(2);
        join(slot, student);
        teaching(otherStudent);
        offer(slot);
        assertEquals(
                "SUPERSEDED",
                preparation
                        .prepare(deliveries.findById(oldDelivery).orElseThrow())
                        .getSkipReason());
    }

    @Test
    void acceptAndTimetableChangeCannotBothCommitConflict() throws Exception {
        UUID slot = occupied(), entry = join(slot, student);
        release(slot);
        offer(slot);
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
                        () -> reply(entry, "accept", student, 1),
                        () -> send("POST", "/users/me/schedule-entries", student, course, null));
        assertTrue(
                codes.equals(List.of(200, 422)) || codes.equals(List.of(201, 422)),
                codes.toString());
        int classes =
                jdbc.queryForObject(
                        "select count(*) from schedule_entries where user_id=?",
                        Integer.class,
                        student.getId());
        assertFalse(waitState(entry).equals("FULFILLED") && classes > 0);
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
