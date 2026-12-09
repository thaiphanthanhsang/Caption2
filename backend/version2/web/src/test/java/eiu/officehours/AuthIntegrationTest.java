package eiu.officehours;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import eiu.officehours.application.port.repository.LecturerProfileRepository;
import eiu.officehours.application.port.repository.UserRepository;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.model.User;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import tools.jackson.databind.*;

import java.net.URI;
import java.net.http.*;
import java.util.*;
import java.util.concurrent.*;

@SpringBootTest(
        classes = eiu.officehours.web.OfficeHoursApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.load-dotenv=false")
@ActiveProfiles("test")
// Test HTTP với PostgreSQL thật nhưng database cô lập; không dùng cấu hình .env của bạn.
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class AuthIntegrationTest {
    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        String url = System.getenv("OFFICEHOURS_TEST_DB_URL");
        if (url == null || !URI.create(url.substring(5)).getPath().endsWith("_test"))
            throw new IllegalStateException("Use a dedicated *_test database");
        registry.add("spring.datasource.url", () -> url);
    }

    @LocalServerPort int port;
    @Autowired ObjectMapper mapper;
    @Autowired UserRepository users;
    @Autowired LecturerProfileRepository profiles;
    @Autowired PasswordEncoder passwords;
    @Autowired JdbcTemplate jdbc;
    @Autowired eiu.officehours.infrastructure.integration.NotificationDeliveryWorker deliveryWorker;
    @MockitoBean JavaMailSender mail;
    final HttpClient client = HttpClient.newHttpClient();
    final List<UUID> created = new ArrayList<>();
    final BlockingQueue<SimpleMailMessage> mailbox = new LinkedBlockingQueue<>();
    static final String PASSWORD = "OfficeHours-test-password";

    @BeforeEach
    void captureMail() {
        doAnswer(
                        invocation -> {
                            mailbox.add(invocation.getArgument(0, SimpleMailMessage.class));
                            return null;
                        })
                .when(mail)
                .send(any(SimpleMailMessage.class));
    }

    @AfterEach
    void cleanup() {
        for (UUID id : created) users.deleteById(id);
    }

    @Test
    void registrationEnforcesRoleEmailAndPasswordContract() throws Exception {
        JsonNode lecturer = register("LECTURER");
        assertTrue(profiles.existsById(UUID.fromString(lecturer.get("id").asString())));
        assertFalse(lecturer.has("accessToken"));
        assertFalse(lecturer.has("passwordHash"));
        var duplicate =
                send(
                        "POST",
                        "/auth/register",
                        null,
                        Map.of(
                                "email",
                                lecturer.get("email").asString().toUpperCase(Locale.ROOT),
                                "password",
                                PASSWORD,
                                "fullName",
                                "Duplicate",
                                "role",
                                "STUDENT"));
        assertEquals(409, duplicate.statusCode());
        assertEquals("EMAIL_ALREADY_EXISTS", json(duplicate).get("error").asString());
        assertEquals(
                400,
                send(
                                "POST",
                                "/auth/register",
                                null,
                                Map.of(
                                        "email",
                                        "bad-role@test.example",
                                        "password",
                                        PASSWORD,
                                        "fullName",
                                        "Injected Admin",
                                        "role",
                                        "ADMIN"))
                        .statusCode());
        assertEquals(
                400,
                send(
                                "POST",
                                "/auth/register",
                                null,
                                Map.of(
                                        "email",
                                        "long@test.example",
                                        "password",
                                        "界".repeat(30),
                                        "fullName",
                                        "Unicode",
                                        "role",
                                        "STUDENT"))
                        .statusCode());
    }

    @Test
    void loginLogoutAndSessionVersionInvalidateAccessAndRefresh() throws Exception {
        JsonNode account = register("STUDENT");
        JsonNode session = login(account);
        assertEquals(900, session.get("expiresIn").asInt());
        assertEquals(200, send("GET", "/users/me", access(session), null).statusCode());
        assertEquals(403, send("GET", "/users", access(session), null).statusCode());
        String hash =
                jdbc.queryForObject(
                        "select token_hash from refresh_tokens where user_id=?",
                        String.class,
                        id(account));
        assertNotEquals(session.get("refreshToken").asString(), hash);
        assertEquals(64, hash.length());
        assertEquals(204, send("POST", "/auth/logout", access(session), null).statusCode());
        assertEquals(401, send("GET", "/users/me", access(session), null).statusCode());
        assertEquals(401, refresh(session).statusCode());
    }

    @Test
    void refreshRotationAndReuseCommitRevocationOfOtherSessions() throws Exception {
        JsonNode account = register("STUDENT");
        JsonNode first = login(account), independent = login(account);
        var rotatedResponse = refresh(first);
        assertEquals(200, rotatedResponse.statusCode());
        JsonNode rotated = json(rotatedResponse);
        assertNotEquals(
                first.get("refreshToken").asString(), rotated.get("refreshToken").asString());
        var replay = refresh(first);
        assertEquals(401, replay.statusCode());
        assertEquals("REFRESH_TOKEN_REUSED", json(replay).get("error").asString());
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from refresh_tokens where user_id=? and revoked_at is"
                                + " null",
                        Integer.class,
                        id(account)));
        assertEquals(401, send("GET", "/users/me", access(independent), null).statusCode());
        assertEquals(401, refresh(rotated).statusCode());
    }

    @Test
    void concurrentRefreshOfOneTokenHasOnlyOneRotationAndThenRevokesOnReuse() throws Exception {
        JsonNode account = register("STUDENT"), session = login(account);
        var pool = Executors.newFixedThreadPool(2);
        // Cho hai request bắt đầu cùng lúc để kiểm tra khóa DB, thay vì chỉ gọi lần lượt.
        var start = new CountDownLatch(1);
        try {
            Callable<Integer> task =
                    () -> {
                        start.await();
                        return refresh(session).statusCode();
                    };
            var first = pool.submit(task);
            var second = pool.submit(task);
            start.countDown();
            var results =
                    List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
            assertEquals(1, results.stream().filter(status -> status == 200).count());
            assertEquals(1, results.stream().filter(status -> status == 401).count());
            assertEquals(
                    0,
                    jdbc.queryForObject(
                            "select count(*) from refresh_tokens where user_id=? and revoked_at is"
                                    + " null",
                            Integer.class,
                            id(account)));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void profilePatchMergesPreferencesAndDistinguishesMissingFromNull() throws Exception {
        JsonNode account = register("STUDENT"), session = login(account);
        var first =
                send(
                        "PATCH",
                        "/users/me",
                        access(session),
                        Map.of(
                                "department",
                                "CS",
                                "notificationPrefs",
                                Map.of("reminders", false)));
        assertEquals(200, first.statusCode());
        assertFalse(json(first).get("notificationPrefs").get("reminders").asBoolean());
        assertTrue(json(first).get("notificationPrefs").get("bookingConfirmed").asBoolean());
        // Đọc bằng request mới để kiểm tra JSONB đã lưu vào DB, không chỉ đổi object trong RAM.
        JsonNode persisted = json(send("GET", "/users/me", access(session), null));
        assertFalse(persisted.get("notificationPrefs").get("reminders").asBoolean());
        assertTrue(persisted.get("notificationPrefs").get("bookingConfirmed").asBoolean());
        var name = send("PATCH", "/users/me", access(session), Map.of("fullName", "Updated Name"));
        assertEquals("CS", json(name).get("department").asString());
        var clear =
                send(
                        "PATCH",
                        "/users/me",
                        access(session),
                        Collections.singletonMap("department", null));
        assertEquals(200, clear.statusCode());
        assertTrue(json(clear).get("department").isNull());
        assertEquals(
                400,
                send(
                                "PATCH",
                                "/users/me",
                                access(session),
                                Map.of("notificationPrefs", Map.of("unknown", true)))
                        .statusCode());
    }

    @Test
    void changePasswordRevokesAllSessionsAndRequiresOldPassword() throws Exception {
        JsonNode account = register("STUDENT"), session = login(account);
        assertEquals(
                400,
                send(
                                "POST",
                                "/users/me/change-password",
                                access(session),
                                Map.of(
                                        "oldPassword",
                                        "incorrect",
                                        "newPassword",
                                        "New-valid-password"))
                        .statusCode());
        assertEquals(
                204,
                send(
                                "POST",
                                "/users/me/change-password",
                                access(session),
                                Map.of(
                                        "oldPassword",
                                        PASSWORD,
                                        "newPassword",
                                        "New-valid-password"))
                        .statusCode());
        assertEquals(401, send("GET", "/users/me", access(session), null).statusCode());
        assertEquals(
                401,
                send(
                                "POST",
                                "/auth/login",
                                null,
                                Map.of(
                                        "email",
                                        account.get("email").asString(),
                                        "password",
                                        PASSWORD))
                        .statusCode());
        assertEquals(
                200,
                send(
                                "POST",
                                "/auth/login",
                                null,
                                Map.of(
                                        "email",
                                        account.get("email").asString(),
                                        "password",
                                        "New-valid-password"))
                        .statusCode());
    }

    @Test
    void forgotAndResetUseMailTokenOnceAndDoNotRevealAccountExistence() throws Exception {
        JsonNode account = register("STUDENT"), session = login(account);
        var known =
                send(
                        "POST",
                        "/auth/forgot-password",
                        null,
                        Map.of("email", account.get("email").asString()));
        var unknown =
                send(
                        "POST",
                        "/auth/forgot-password",
                        null,
                        Map.of("email", UUID.randomUUID() + "@absent.test"));
        assertEquals(202, known.statusCode());
        assertEquals(202, unknown.statusCode());
        assertEquals(known.body(), unknown.body());
        deliveryWorker.processBatch();
        SimpleMailMessage delivered = mailbox.poll(5, TimeUnit.SECONDS);
        assertNotNull(delivered);
        String raw = Objects.requireNonNull(delivered.getText()).split("token=")[1].strip();
        assertEquals(43, raw.length());
        assertNotEquals(
                raw,
                jdbc.queryForObject(
                        "select token_hash from password_reset_tokens where user_id=?",
                        String.class,
                        id(account)));
        assertEquals(
                204,
                send(
                                "POST",
                                "/auth/reset-password",
                                null,
                                Map.of("token", raw, "newPassword", "Reset-valid-password"))
                        .statusCode());
        assertEquals(
                400,
                send(
                                "POST",
                                "/auth/reset-password",
                                null,
                                Map.of("token", raw, "newPassword", "Reset-again-password"))
                        .statusCode());
        assertEquals(401, send("GET", "/users/me", access(session), null).statusCode());
        assertEquals(
                200,
                send(
                                "POST",
                                "/auth/login",
                                null,
                                Map.of(
                                        "email",
                                        account.get("email").asString(),
                                        "password",
                                        "Reset-valid-password"))
                        .statusCode());
    }

    @Test
    void expiredResetAndRefreshTokensAreRejected() throws Exception {
        JsonNode account = register("STUDENT"), session = login(account);
        jdbc.update(
                "update refresh_tokens set expires_at=now()-interval '1 minute' where user_id=?",
                id(account));
        assertEquals(401, refresh(session).statusCode());
        send(
                "POST",
                "/auth/forgot-password",
                null,
                Map.of("email", account.get("email").asString()));
        deliveryWorker.processBatch();
        SimpleMailMessage delivered = mailbox.poll(5, TimeUnit.SECONDS);
        assertNotNull(delivered);
        String raw = Objects.requireNonNull(delivered.getText()).split("token=")[1].strip();
        jdbc.update(
                "update password_reset_tokens set expires_at=now()-interval '1 minute' where"
                        + " user_id=?",
                id(account));
        assertEquals(
                400,
                send(
                                "POST",
                                "/auth/reset-password",
                                null,
                                Map.of("token", raw, "newPassword", PASSWORD))
                        .statusCode());
    }

    @Test
    void concurrentResetSubmissionsConsumeTheTokenOnlyOnce() throws Exception {
        JsonNode account = register("STUDENT"), session = login(account);
        send(
                "POST",
                "/auth/forgot-password",
                null,
                Map.of("email", account.get("email").asString()));
        deliveryWorker.processBatch();
        SimpleMailMessage delivered = mailbox.poll(5, TimeUnit.SECONDS);
        assertNotNull(delivered);
        String raw = Objects.requireNonNull(delivered.getText()).split("token=")[1].strip();
        var pool = Executors.newFixedThreadPool(2);
        // Cho hai request bắt đầu cùng lúc để kiểm tra khóa DB, thay vì chỉ gọi lần lượt.
        var start = new CountDownLatch(1);
        try {
            Callable<Integer> action =
                    () -> {
                        start.await();
                        return send(
                                        "POST",
                                        "/auth/reset-password",
                                        null,
                                        Map.of(
                                                "token",
                                                raw,
                                                "newPassword",
                                                "Concurrent-reset-password"))
                                .statusCode();
                    };
            var first = pool.submit(action);
            var second = pool.submit(action);
            start.countDown();
            var results =
                    List.of(first.get(15, TimeUnit.SECONDS), second.get(15, TimeUnit.SECONDS));
            assertEquals(1, results.stream().filter(status -> status == 204).count());
            assertEquals(1, results.stream().filter(status -> status == 400).count());
            assertEquals(401, send("GET", "/users/me", access(session), null).statusCode());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void administratorCanFilterChangeRoleAndDeactivateAndCannotRemoveLastAdmin() throws Exception {
        User admin =
                users.saveAndFlush(
                        User.builder()
                                .email(UUID.randomUUID() + "@admin.test")
                                .fullName("Administrator")
                                .passwordHash(passwords.encode(PASSWORD))
                                .role(UserRole.ADMIN)
                                .build());
        created.add(admin.getId());
        JsonNode adminSession =
                json(
                        send(
                                "POST",
                                "/auth/login",
                                null,
                                Map.of("email", admin.getEmail(), "password", PASSWORD)));
        JsonNode student = register("STUDENT"), oldSession = login(student);
        var listed =
                send(
                        "GET",
                        "/users?role=STUDENT&size=1&sort=fullName,asc",
                        access(adminSession),
                        null);
        assertEquals(200, listed.statusCode());
        assertTrue(json(listed).has("content"));
        assertTrue(json(listed).has("totalElements"));
        var filtered =
                send(
                        "GET",
                        "/users?q=" + student.get("email").asString() + "&role=STUDENT&active=true",
                        access(adminSession),
                        null);
        assertEquals(200, filtered.statusCode());
        assertEquals(1, json(filtered).get("totalElements").asInt());
        assertEquals(
                id(student).toString(), json(filtered).get("content").get(0).get("id").asString());
        assertEquals(
                0,
                json(send(
                                "GET",
                                "/users?q=" + student.get("email").asString() + "&role=LECTURER",
                                access(adminSession),
                                null))
                        .get("totalElements")
                        .asInt());
        assertEquals(
                0,
                json(send(
                                "GET",
                                "/users?q="
                                        + student.get("email").asString()
                                        + "&department=UnassignedDepartment",
                                access(adminSession),
                                null))
                        .get("totalElements")
                        .asInt());
        // % và _ là ký tự tìm kiếm bình thường, không được mở rộng thành SQL wildcard.
        assertEquals(
                0,
                json(send("GET", "/users?q=%25", access(adminSession), null))
                        .get("totalElements")
                        .asInt());
        assertEquals(
                0,
                json(send("GET", "/users?q=_", access(adminSession), null))
                        .get("totalElements")
                        .asInt());
        assertEquals(
                400, send("GET", "/users/not-a-uuid", access(adminSession), null).statusCode());
        var promote =
                send(
                        "PATCH",
                        "/users/" + id(student),
                        access(adminSession),
                        Map.of("role", "LECTURER"));
        assertEquals(200, promote.statusCode());
        assertTrue(profiles.existsById(id(student)));
        assertEquals(401, send("GET", "/users/me", access(oldSession), null).statusCode());
        JsonNode lecturerSession = login(student);
        UUID slot = UUID.randomUUID();
        jdbc.update(
                "insert into slots(id,lecturer_id,start_at,end_at) values (?,?,now()+interval '1"
                        + " day',now()+interval '1 day 30 minutes')",
                slot,
                id(student));
        try {
            var blocked =
                    send(
                            "PATCH",
                            "/users/" + id(student),
                            access(adminSession),
                            Map.of("role", "STUDENT"));
            assertEquals(409, blocked.statusCode());
            assertEquals("ROLE_HAS_DEPENDENCIES", json(blocked).get("error").asString());
        } finally {
            jdbc.update("delete from slots where id=?", slot);
        }
        assertEquals(
                204,
                send("DELETE", "/users/" + id(student), access(adminSession), null).statusCode());
        assertEquals(
                1,
                json(send(
                                "GET",
                                "/users?q=" + student.get("email").asString() + "&active=false",
                                access(adminSession),
                                null))
                        .get("totalElements")
                        .asInt());
        assertEquals(401, send("GET", "/users/me", access(lecturerSession), null).statusCode());
        assertEquals(
                401,
                send(
                                "POST",
                                "/auth/login",
                                null,
                                Map.of(
                                        "email",
                                        student.get("email").asString(),
                                        "password",
                                        PASSWORD))
                        .statusCode());
        assertEquals(
                409,
                send("DELETE", "/users/" + admin.getId(), access(adminSession), null).statusCode());
        assertEquals(
                409,
                send(
                                "PATCH",
                                "/users/" + admin.getId(),
                                access(adminSession),
                                Map.of("role", "STUDENT"))
                        .statusCode());
    }

    private JsonNode register(String role) throws Exception {
        var response =
                send(
                        "POST",
                        "/auth/register",
                        null,
                        Map.of(
                                "email",
                                UUID.randomUUID() + "@officehours.test",
                                "password",
                                PASSWORD,
                                "fullName",
                                "Integration User",
                                "role",
                                role));
        assertEquals(201, response.statusCode(), response.body());
        JsonNode account = json(response);
        created.add(id(account));
        return account;
    }

    private JsonNode login(JsonNode account) throws Exception {
        var response =
                send(
                        "POST",
                        "/auth/login",
                        null,
                        Map.of("email", account.get("email").asString(), "password", PASSWORD));
        assertEquals(200, response.statusCode(), response.body());
        return json(response);
    }

    private HttpResponse<String> refresh(JsonNode session) throws Exception {
        return send(
                "POST",
                "/auth/refresh",
                null,
                Map.of("refreshToken", session.get("refreshToken").asString()));
    }

    private UUID id(JsonNode account) {
        return UUID.fromString(account.get("id").asString());
    }

    private String access(JsonNode session) {
        return session.get("accessToken").asString();
    }

    private JsonNode json(HttpResponse<String> response) {
        return mapper.readTree(response.body());
    }

    private HttpResponse<String> send(String method, String path, String bearer, Object body)
            throws Exception {
        var request =
                HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
                        .header("Content-Type", "application/json");
        if (bearer != null) request.header("Authorization", "Bearer " + bearer);
        return client.send(
                request.method(
                                method,
                                body == null
                                        ? HttpRequest.BodyPublishers.noBody()
                                        : HttpRequest.BodyPublishers.ofString(
                                                mapper.writeValueAsString(body)))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }
}
