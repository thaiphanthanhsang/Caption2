package eiu.officehours;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.service.*;
import eiu.officehours.application.settings.JwtProperties;
import eiu.officehours.application.settings.NotificationProperties;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.model.*;
import eiu.officehours.infrastructure.integration.NotificationDeliveryWorker;
import eiu.officehours.infrastructure.integration.NotificationMailService;
import eiu.officehours.web.stream.NotificationStreamService;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.*;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import tools.jackson.databind.*;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@SpringBootTest(
        classes = eiu.officehours.web.OfficeHoursApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "app.load-dotenv=false",
            "spring.jpa.properties.hibernate.generate_statistics=false"
        })
@ActiveProfiles("test")
@Import(NotificationIntegrationTest.FixedTimeConfiguration.class)
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class NotificationIntegrationTest {
    static class TestClock extends Clock {
        volatile Instant current = Instant.now();

        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        public Clock withZone(ZoneId zone) {
            return Clock.fixed(current, zone);
        }

        public Instant instant() {
            return current;
        }

        void advance(Duration duration) {
            current = current.plus(duration);
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FixedTimeConfiguration {
        @Bean
        @Primary
        TestClock notificationTestClock() {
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
    @jakarta.persistence.PersistenceContext jakarta.persistence.EntityManager entityManager;
    @Autowired TestClock clock;
    @Autowired NotificationService service;
    @Autowired NotificationDeliveryWorker worker;
    @Autowired NotificationDeliveryStateService state;
    @Autowired NotificationDeliveryPreparationService preparation;
    @Autowired NotificationMailService mailService;
    @Autowired NotificationReminderService reminders;
    @Autowired NotificationStreamService streams;
    @Autowired NotificationProperties settings;
    @Autowired PlatformTransactionManager transactionManager;
    @Autowired ResetTokenDerivationService derivation;
    @MockitoBean JavaMailSender mail;
    final Queue<SimpleMailMessage> mailbox = new ConcurrentLinkedQueue<>();
    final Queue<SimpleMailMessage> attempts = new ConcurrentLinkedQueue<>();
    final AtomicInteger failures = new AtomicInteger();
    final HttpClient client = HttpClient.newHttpClient();
    final List<UUID> accounts = new ArrayList<>();
    final List<UUID> terms = new ArrayList<>();
    User student, otherStudent, lecturer, otherLecturer, admin;
    Semester semester;

    @BeforeEach
    void setup() {
        clock.current = Instant.now().truncatedTo(java.time.temporal.ChronoUnit.SECONDS);
        settings.setBatchSize(20);
        settings.setMaxAttempts(5);
        mailbox.clear();
        attempts.clear();
        failures.set(0);
        reset(mail);
        doAnswer(
                        invocation -> {
                            SimpleMailMessage message =
                                    invocation.getArgument(0, SimpleMailMessage.class);
                            attempts.add(message);
                            if (failures.getAndUpdate(value -> Math.max(0, value - 1)) > 0)
                                throw new MailSendException("fixture");
                            mailbox.add(message);
                            return null;
                        })
                .when(mail)
                .send(any(SimpleMailMessage.class));
        student = account(UserRole.STUDENT, "Student");
        otherStudent = account(UserRole.STUDENT, "Other student");
        lecturer = account(UserRole.LECTURER, "P8 Alice");
        otherLecturer = account(UserRole.LECTURER, "P8 Bob");
        admin = account(UserRole.ADMIN, "Admin");
        semester =
                semesters.saveAndFlush(
                        Semester.builder()
                                .name("P8")
                                .startDate(LocalDate.now().minusDays(2))
                                .endDate(LocalDate.now().plusDays(30))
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
    void ownPagedLocaleAndDtoNeverExposePayloadOrOtherRecipients() throws Exception {
        UUID first = publish(student, "booking.confirmed", null),
                second = publish(student, "booking.cancelled", null);
        publish(otherStudent, "booking.confirmed", null);
        JsonNode page =
                json(
                        request(
                                "GET",
                                "/notifications?size=1&page=1",
                                student,
                                null,
                                "vi-VN,vi;q=0.9,en;q=0.5",
                                null),
                        200);
        assertEquals(2, page.get("totalElements").asInt());
        assertEquals(2, page.get("totalPages").asInt());
        JsonNode dto = page.get("content").get(0);
        assertEquals(7, dto.size());
        assertEquals("Lịch hẹn đã được xác nhận", dto.get("title").asString());
        assertFalse(dto.has("payload"));
        assertFalse(dto.toString().contains("private.example"));
        assertFalse(dto.toString().contains(student.getEmail()));
        assertEquals(0, json(get("/notifications", admin), 200).get("totalElements").asInt());
    }

    @Test
    void readAndReadAllAreIdempotentAndOwnerOnlyEvenForAdmin() throws Exception {
        UUID first = publish(student, "booking.pending", null),
                second = publish(student, "booking.cancelled", null),
                foreign = publish(otherStudent, "booking.pending", null);
        assertEquals(
                404,
                send("POST", "/notifications/" + first + "/read", admin, null, null).statusCode());
        assertEquals(
                404,
                send("POST", "/notifications/" + foreign + "/read", student, null, null)
                        .statusCode());
        assertEquals(
                204,
                send("POST", "/notifications/" + first + "/read", student, null, null)
                        .statusCode());
        Instant before =
                jdbc.queryForObject(
                                "select read_at from notifications where id=?",
                                java.sql.Timestamp.class,
                                first)
                        .toInstant();
        clock.advance(Duration.ofSeconds(2));
        assertEquals(
                204,
                send("POST", "/notifications/" + first + "/read", student, null, null)
                        .statusCode());
        assertEquals(
                before,
                jdbc.queryForObject(
                                "select read_at from notifications where id=?",
                                java.sql.Timestamp.class,
                                first)
                        .toInstant());
        assertEquals(
                1,
                json(get("/notifications?unreadOnly=true&size=1", student), 200)
                        .get("totalElements")
                        .asInt());
        assertEquals(
                204, send("POST", "/notifications/read-all", student, null, null).statusCode());
        assertEquals(
                0,
                json(get("/notifications?unreadOnly=true", student), 200)
                        .get("totalElements")
                        .asInt());
        assertEquals(
                1,
                json(get("/notifications?unreadOnly=true", otherStudent), 200)
                        .get("totalElements")
                        .asInt());
    }

    @Test
    void cursorAndInclusiveSinceKeepNotificationsWithEqualTimestamps() throws Exception {
        publish(student, "booking.pending", null);
        String cursor = json(get("/notifications", student), 200).get("cursor").asString();
        publish(student, "booking.cancelled", null);
        assertEquals(
                1,
                json(get("/notifications?after=" + cursor, student), 200)
                        .get("totalElements")
                        .asInt());
        assertEquals(
                2,
                json(get("/notifications?since=" + clock.instant(), student), 200)
                        .get("totalElements")
                        .asInt());
        assertEquals(400, get("/notifications?after=-1", student).statusCode());
        assertEquals(400, get("/notifications?after=9223372036854775807", student).statusCode());
        assertEquals(400, get("/notifications?size=101", student).statusCode());
    }

    @Test
    void bookingNotificationsQueueAtomicallyAndSupersededPendingEmailsAreSkipped()
            throws Exception {
        UUID slot = slot(lecturer, future(48));
        UUID first = id(create(slot, student));
        create(slot, otherStudent);
        action(first, "confirm", lecturer);
        assertEquals(
                4,
                jdbc.queryForObject("select count(*) from notification_deliveries", Integer.class));
        assertEquals(4, worker.processBatch());
        assertEquals(2, mailbox.size());
        assertEquals(
                2,
                jdbc.queryForObject(
                        "select count(*) from notification_deliveries where status='SKIPPED' and"
                                + " last_failure='SUPERSEDED'",
                        Integer.class));
        assertTrue(
                mailbox.stream()
                        .noneMatch(
                                message ->
                                        Arrays.asList(message.getTo())
                                                .contains(lecturer.getEmail())));
    }

    @Test
    void preferenceChangesBeforeDeliverySuppressEmailButKeepInAppAndSse() throws Exception {
        UUID booking = confirmed(student, 48);
        UUID notification = publish(student, "booking.confirmed", booking);
        jdbc.update(
                "update users set"
                    + " notification_prefs=jsonb_set(notification_prefs,'{bookingConfirmed}','false')"
                    + " where id=?",
                student.getId());
        worker.processBatch();
        assertTrue(mailbox.isEmpty());
        assertEquals(
                "PREFERENCE_DISABLED",
                jdbc.queryForObject(
                        "select last_failure from notification_deliveries where notification_id=?",
                        String.class,
                        notification));
        assertEquals(1, json(get("/notifications", student), 200).get("totalElements").asInt());
    }

    @Test
    void smtpFailureRetriesFromDatabaseWithSameWorkerStateAfterRestart() throws Exception {
        publish(student, "booking.confirmed", confirmed(student, 48));
        failures.set(1);
        assertEquals(1, worker.processBatch());
        assertEquals("RETRY", deliveryStatus());
        assertTrue(mailbox.isEmpty());
        assertEquals(0, worker.processBatch());
        clock.advance(Duration.ofSeconds(31));
        NotificationDeliveryWorker restarted =
                new NotificationDeliveryWorker(state, preparation, mailService, settings);
        assertEquals(1, restarted.processBatch());
        assertEquals("SENT", deliveryStatus());
        assertEquals(1, mailbox.size());
        assertEquals(
                2,
                jdbc.queryForObject("select attempts from notification_deliveries", Integer.class));
    }

    @Test
    void repeatedFailuresReachDeadStateAndDoNotLoopForever() throws Exception {
        settings.setMaxAttempts(2);
        publish(student, "booking.confirmed", confirmed(student, 48));
        failures.set(5);
        worker.processBatch();
        clock.advance(Duration.ofSeconds(31));
        worker.processBatch();
        assertEquals("DEAD", deliveryStatus());
        clock.advance(Duration.ofHours(1));
        assertEquals(0, worker.processBatch());
        assertTrue(mailbox.isEmpty());
    }

    @Test
    void expiredLeaseCanBeReclaimedAndOldWorkerCannotOverwriteNewClaim() throws Exception {
        publish(student, "booking.confirmed", confirmed(student, 48));
        NotificationDelivery old = state.claim();
        assertNotNull(old);
        assertEquals("PROCESSING", deliveryStatus());
        clock.advance(settings.getLease().plusSeconds(1));
        NotificationDelivery fresh = state.claim();
        assertNotNull(fresh);
        assertNotEquals(old.getClaimToken(), fresh.getClaimToken());
        state.finish(old, "SENT", null);
        assertEquals("PROCESSING", deliveryStatus());
        state.finish(fresh, "SENT", null);
        assertEquals("SENT", deliveryStatus());
    }

    @Test
    void exhaustedCrashedLeaseBecomesDeadWithoutAnotherSend() throws Exception {
        settings.setMaxAttempts(1);
        publish(student, "booking.confirmed", confirmed(student, 48));
        assertNotNull(state.claim());
        clock.advance(settings.getLease().plusSeconds(1));
        assertNull(state.claim());
        assertEquals("DEAD", deliveryStatus());
    }

    @Test
    void durableResetStoresOnlyHashAndRetriesSameOneTimeToken() throws Exception {
        assertEquals(
                202,
                send(
                                "POST",
                                "/auth/forgot-password",
                                null,
                                Map.of("email", student.getEmail()),
                                null)
                        .statusCode());
        failures.set(1);
        worker.processBatch();
        assertEquals("RETRY", deliveryStatus());
        String first = attempts.peek().getText().split("token=")[1].strip();
        String stored =
                jdbc.queryForObject(
                        "select row_to_json(d)::text from notification_deliveries d", String.class);
        assertFalse(stored.contains(first));
        assertFalse(stored.contains("reset-password?token="));
        assertNotEquals(
                first,
                jdbc.queryForObject(
                        "select token_hash from password_reset_tokens where user_id=?",
                        String.class,
                        student.getId()));
        clock.advance(Duration.ofSeconds(31));
        new NotificationDeliveryWorker(state, preparation, mailService, settings).processBatch();
        String retried = mailbox.peek().getText().split("token=")[1].strip();
        assertTrue(Objects.equals(first, retried));
        assertEquals(
                204,
                send(
                                "POST",
                                "/auth/reset-password",
                                null,
                                Map.of("token", retried, "newPassword", "Valid-reset-password"),
                                null)
                        .statusCode());
        assertEquals(
                400,
                send(
                                "POST",
                                "/auth/reset-password",
                                null,
                                Map.of("token", retried, "newPassword", "Another-password"),
                                null)
                        .statusCode());
    }

    @Test
    void laterForgotInvalidatesOldQueuedResetAndUnknownEmailIsNeutral() throws Exception {
        HttpResponse<String> first =
                send(
                        "POST",
                        "/auth/forgot-password",
                        null,
                        Map.of("email", student.getEmail()),
                        null);
        HttpResponse<String> unknown =
                send(
                        "POST",
                        "/auth/forgot-password",
                        null,
                        Map.of("email", "missing@p8.test"),
                        null);
        assertEquals(first.body(), unknown.body());
        send("POST", "/auth/forgot-password", null, Map.of("email", student.getEmail()), null);
        worker.processBatch();
        assertEquals(1, mailbox.size());
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from notification_deliveries where"
                                + " last_failure='RESET_INVALIDATED'",
                        Integer.class));
    }

    @Test
    void expiredOrInactiveResetCannotBeDelivered() throws Exception {
        send("POST", "/auth/forgot-password", null, Map.of("email", student.getEmail()), null);
        jdbc.update(
                "update password_reset_tokens set expires_at=? where user_id=?",
                java.sql.Timestamp.from(clock.instant()),
                student.getId());
        worker.processBatch();
        assertTrue(mailbox.isEmpty());
        assertEquals("SKIPPED", deliveryStatus());
    }

    @Test
    void remindersAreDeduplicatedForOwnerGroupAndLecturer() throws Exception {
        UUID booking = confirmed(student, 2);
        jdbc.update("update bookings set is_group=true where id=?", booking);
        jdbc.update(
                "insert into booking_participants(booking_id,student_id) values (?,?)",
                booking,
                otherStudent.getId());
        assertEquals(3, reminders.generate(booking));
        assertEquals(0, reminders.generate(booking));
        worker.processBatch();
        assertEquals(3, mailbox.size());
        assertEquals(
                3,
                jdbc.queryForObject(
                        "select count(*) from notifications where type='reminder.upcoming'",
                        Integer.class));
    }

    @Test
    void cancelledReminderAndDisabledPreferenceDoNotSendStaleMail() throws Exception {
        UUID booking = confirmed(student, 2);
        assertEquals(2, reminders.generate(booking));
        jdbc.update("update bookings set status='CANCELLED' where id=?", booking);
        worker.processBatch();
        assertTrue(mailbox.isEmpty());
        assertEquals(
                2,
                jdbc.queryForObject(
                        "select count(*) from notification_deliveries where status='SKIPPED'",
                        Integer.class));
    }

    @Test
    void reminderCandidateBatchAdvancesPastAlreadyNotifiedBookings() throws Exception {
        settings.setBatchSize(1);
        UUID first = confirmed(student, 2), second = confirmed(otherStudent, 3);
        assertEquals(List.of(first), reminders.candidates());
        reminders.generate(first);
        assertEquals(List.of(second), reminders.candidates());
        reminders.generate(second);
        assertTrue(reminders.candidates().isEmpty());
    }

    @Test
    void inactiveRecipientsAreSkippedWithoutRemovingHistory() throws Exception {
        publish(student, "booking.confirmed", confirmed(student, 48));
        jdbc.update("update users set is_active=false where id=?", student.getId());
        worker.processBatch();
        assertEquals("SKIPPED", deliveryStatus());
        assertTrue(mailbox.isEmpty());
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from notifications where user_id=?",
                        Integer.class,
                        student.getId()));
    }

    @Test
    void concurrentWorkerDoesNotClaimProcessingJobAndSmtpHoldsNoUserLock() throws Exception {
        publish(student, "booking.confirmed", confirmed(student, 48));
        CountDownLatch sending = new CountDownLatch(1), release = new CountDownLatch(1);
        doAnswer(
                        invocation -> {
                            sending.countDown();
                            assertTrue(release.await(8, TimeUnit.SECONDS));
                            mailbox.add(invocation.getArgument(0, SimpleMailMessage.class));
                            return null;
                        })
                .when(mail)
                .send(any(SimpleMailMessage.class));
        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<Integer> running = executor.submit(() -> worker.processBatch());
        try {
            assertTrue(sending.await(5, TimeUnit.SECONDS));
            assertEquals(
                    0,
                    new NotificationDeliveryWorker(state, preparation, mailService, settings)
                            .processBatch());
            new TransactionTemplate(transactionManager)
                    .execute(
                            status ->
                                    jdbc.queryForObject(
                                            "select id from users where id=? for update nowait",
                                            UUID.class,
                                            student.getId()));
            release.countDown();
            assertEquals(1, running.get(8, TimeUnit.SECONDS));
            assertEquals(1, mailbox.size());
        } finally {
            release.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void rolledBackPublisherNeverLeavesNotificationOrDeliveryToSend() {
        new TransactionTemplate(transactionManager)
                .execute(
                        status -> {
                            service.publish(student, "booking.cancelled", "{}", null);
                            entityManager.flush();
                            assertEquals(0, worker.processBatch());
                            status.setRollbackOnly();
                            return null;
                        });
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from notifications where user_id=?",
                        Integer.class,
                        student.getId()));
        assertEquals(0, worker.processBatch());
        assertTrue(mailbox.isEmpty());
    }

    @Test
    void sseReplaysOwnerLocaleAndLastEventIdWithoutOtherUsersData() throws Exception {
        publish(student, "booking.confirmed", null);
        publish(otherStudent, "booking.cancelled", null);
        String last;
        try (InputStream body = openStream(student, "after=0", null, "vi");
                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(
                                        body, java.nio.charset.StandardCharsets.UTF_8))) {
            Event event = event(reader, "booking.confirmed");
            assertEquals(
                    "Lịch hẹn đã được xác nhận",
                    mapper.readTree(event.data).get("title").asString());
            last = event.id;
        }
        UUID added = publish(student, "booking.cancelled", null);
        try (InputStream body = openStream(student, "", last, "en");
                BufferedReader reader =
                        new BufferedReader(
                                new InputStreamReader(
                                        body, java.nio.charset.StandardCharsets.UTF_8))) {
            Event event = event(reader, "booking.cancelled");
            assertEquals(added.toString(), mapper.readTree(event.data).get("id").asString());
            assertTrue(Long.parseLong(event.id) > Long.parseLong(last));
        }
    }

    @Test
    void sseRechecksSessionVersionAndClosesRevokedConnection() throws Exception {
        try (InputStream body = openStream(student, "", null, "en");
                BufferedReader reader = new BufferedReader(new InputStreamReader(body))) {
            event(reader, "ready");
            jdbc.update("update users set auth_version=auth_version+1 where id=?", student.getId());
            streams.poll();
            assertEquals(
                    401,
                    mapper.readTree(event(reader, "session-expired").data).get("status").asInt());
        }
    }

    @Test
    void publishCommitOrderPreventsSseCursorSkippingUncommittedLowerSequence() throws Exception {
        CountDownLatch firstPublished = new CountDownLatch(1),
                commitFirst = new CountDownLatch(1),
                secondPublished = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<?> first =
                    executor.submit(
                            () ->
                                    new TransactionTemplate(transactionManager)
                                            .execute(
                                                    status -> {
                                                        service.publish(
                                                                student,
                                                                "booking.pending",
                                                                "{}",
                                                                null);
                                                        firstPublished.countDown();
                                                        try {
                                                            commitFirst.await(5, TimeUnit.SECONDS);
                                                        } catch (InterruptedException exception) {
                                                            throw new RuntimeException(exception);
                                                        }
                                                        return null;
                                                    }));
            assertTrue(firstPublished.await(5, TimeUnit.SECONDS));
            Future<?> second =
                    executor.submit(
                            () ->
                                    new TransactionTemplate(transactionManager)
                                            .execute(
                                                    status -> {
                                                        service.publish(
                                                                otherStudent,
                                                                "booking.pending",
                                                                "{}",
                                                                null);
                                                        secondPublished.countDown();
                                                        return null;
                                                    }));
            assertFalse(secondPublished.await(150, TimeUnit.MILLISECONDS));
            assertEquals(0, json(get("/notifications", student), 200).get("totalElements").asInt());
            commitFirst.countDown();
            first.get(5, TimeUnit.SECONDS);
            second.get(5, TimeUnit.SECONDS);
            assertEquals(
                    1,
                    json(get("/notifications?after=0", student), 200).get("totalElements").asInt());
        } finally {
            commitFirst.countDown();
            executor.shutdownNow();
        }
    }

    @Test
    void sseExpiresEvenWhenAnIdleConnectionHasNoNewNotification() throws Exception {
        try (InputStream body = openStream(student, "", null, "en");
                BufferedReader reader = new BufferedReader(new InputStreamReader(body))) {
            event(reader, "ready");
            clock.advance(Duration.ofDays(4));
            streams.poll();
            assertEquals(
                    401,
                    mapper.readTree(event(reader, "session-expired").data).get("status").asInt());
        }
    }

    @Test
    void queuedWaitlistOfferIsNotMailedAfterItsExpiry() {
        UUID slot = slot(lecturer, future(2)), entry = UUID.randomUUID();
        jdbc.update(
                "insert into"
                    + " waitlist_entries(id,slot_id,student_id,status,offered_at,offer_expires_at)"
                    + " values (?,?,?,'OFFERED',?,?)",
                entry,
                slot,
                student.getId(),
                java.sql.Timestamp.from(clock.instant()),
                java.sql.Timestamp.from(clock.instant().plusSeconds(30)));
        new TransactionTemplate(transactionManager)
                .execute(
                        status ->
                                service.publish(
                                        student,
                                        "waitlist.offered",
                                        mapper.writeValueAsString(
                                                Map.of(
                                                        "waitlistId",
                                                        entry,
                                                        "lecturerName",
                                                        "P8",
                                                        "startAt",
                                                        clock.instant().plusSeconds(7200))),
                                        null));
        clock.advance(Duration.ofSeconds(31));
        worker.processBatch();
        assertTrue(mailbox.isEmpty());
        assertEquals(
                "OFFER_EXPIRED",
                jdbc.queryForObject(
                        "select last_failure from notification_deliveries", String.class));
    }

    @Test
    void resetKeyRotationSkipsOldJobWithoutPersistingOrSendingNewRawToken() throws Exception {
        send("POST", "/auth/forgot-password", null, Map.of("email", student.getEmail()), null);
        String original = properties.getSecretKey();
        try {
            properties.setSecretKey("rotated-test-key-that-is-at-least-32-bytes");
            worker.processBatch();
        } finally {
            properties.setSecretKey(original);
        }
        assertTrue(mailbox.isEmpty());
        assertEquals(
                "RESET_KEY_CHANGED",
                jdbc.queryForObject(
                        "select last_failure from notification_deliveries", String.class));
    }

    private String future(int hours) {
        return clock.instant().plus(Duration.ofHours(hours)).toString();
    }

    private UUID confirmed(User owner, int hours) {
        return book(slot(lecturer, future(hours)), owner, "CONFIRMED");
    }

    private UUID publish(User recipient, String type, UUID bookingId) {
        Map<String, Object> data = new HashMap<>();
        data.put("lecturerName", "Dr. P8");
        data.put("startAt", clock.instant().plus(Duration.ofDays(2)));
        data.put("meetingUrl", "https://private.example/secret");
        if (bookingId != null) data.put("bookingId", bookingId);
        return new TransactionTemplate(transactionManager)
                .execute(
                        status ->
                                service.publish(
                                        recipient, type, mapper.writeValueAsString(data), null));
    }

    private String deliveryStatus() {
        return jdbc.queryForObject("select status from notification_deliveries", String.class);
    }

    private HttpResponse<String> request(
            String method, String path, User user, Object data, String language, String lastId)
            throws Exception {
        HttpRequest.Builder builder = authorized(path, user);
        if (language != null) builder.header("Accept-Language", language);
        if (lastId != null) builder.header("Last-Event-ID", lastId);
        return client.send(
                builder.header("Content-Type", "application/json")
                        .method(
                                method,
                                data == null
                                        ? HttpRequest.BodyPublishers.noBody()
                                        : HttpRequest.BodyPublishers.ofString(
                                                mapper.writeValueAsString(data)))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder authorized(String path, User user) {
        HttpRequest.Builder builder =
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
                        .timeout(Duration.ofSeconds(15));
        if (user != null) {
            JwtClaimsSet claims =
                    JwtClaimsSet.builder()
                            .subject(user.getId().toString())
                            .issuer(properties.getIssuer())
                            .audience(List.of(properties.getAudience()))
                            .issuedAt(Instant.now())
                            .expiresAt(Instant.now().plus(Duration.ofDays(3)))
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

    private InputStream openStream(User user, String query, String lastId, String language)
            throws Exception {
        HttpRequest.Builder builder =
                authorized("/notifications/stream" + (query.isEmpty() ? "" : "?" + query), user)
                        .header("Accept-Language", language);
        if (lastId != null) builder.header("Last-Event-ID", lastId);
        HttpResponse<InputStream> response =
                client.send(builder.GET().build(), HttpResponse.BodyHandlers.ofInputStream());
        assertEquals(200, response.statusCode());
        return response.body();
    }

    private static class Event {
        String id = "", data = "", name = "";
    }

    private Event event(BufferedReader reader, String name) throws Exception {
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            return executor.submit(
                            () -> {
                                Event current = new Event();
                                String line;
                                while ((line = reader.readLine()) != null) {
                                    if (line.startsWith("id:"))
                                        current.id = line.substring(3).strip();
                                    if (line.startsWith("event:"))
                                        current.name = line.substring(6).strip();
                                    if (line.startsWith("data:"))
                                        current.data = line.substring(5).strip();
                                    if (line.isEmpty()) {
                                        if (current.name.equals(name)) return current;
                                        current = new Event();
                                    }
                                }
                                throw new AssertionError("Stream ended before " + name);
                            })
                    .get(8, TimeUnit.SECONDS);
        } finally {
            executor.shutdownNow();
        }
    }

    private User account(UserRole role, String name) {
        User user =
                users.saveAndFlush(
                        User.builder()
                                .email(UUID.randomUUID() + "@p8.test")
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
                            .expiresAt(Instant.now().plus(Duration.ofDays(3)))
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
