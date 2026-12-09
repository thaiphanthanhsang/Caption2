package eiu.officehours;

import static org.junit.jupiter.api.Assertions.*;

import eiu.officehours.application.dto.response.ApiProblem;
import eiu.officehours.application.port.repository.LecturerProfileRepository;
import eiu.officehours.application.port.repository.SemesterRepository;
import eiu.officehours.application.port.repository.UserRepository;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.BookingError;
import eiu.officehours.domain.model.User;
import eiu.officehours.infrastructure.configuration.DevDataSeeder;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

import lombok.*;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.*;
import java.sql.*;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

import javax.sql.DataSource;

@SpringBootTest(
        classes = eiu.officehours.web.OfficeHoursApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "app.load-dotenv=false")
@ActiveProfiles("test")
@Import(FoundationIntegrationTest.ProbeConfiguration.class)
@EnabledIfEnvironmentVariable(named = "OFFICEHOURS_TEST_DB_URL", matches = "jdbc:postgresql:.*")
class FoundationIntegrationTest {
    @DynamicPropertySource
    static void verifyTargetBeforeMigrations(DynamicPropertyRegistry registry) {
        String url = System.getenv("OFFICEHOURS_TEST_DB_URL");
        if (url == null
                || !URI.create(url.substring("jdbc:".length())).getPath().endsWith("_test")) {
            throw new IllegalStateException(
                    "Integration migrations require an explicit dedicated *_test database");
        }
        registry.add("spring.datasource.url", () -> url);
    }

    @Autowired DataSource dataSource;
    @Autowired Flyway flyway;
    @Autowired UserRepository users;
    @Autowired LecturerProfileRepository lecturerProfiles;
    @Autowired SemesterRepository semesters;
    @Autowired PasswordEncoder passwords;
    @Autowired JwtEncoder encoder;
    @Autowired ObjectMapper mapper;
    @LocalServerPort int port;
    private final HttpClient client = HttpClient.newHttpClient();
    private final List<UUID> tokenAccounts = new ArrayList<>();

    @AfterEach
    void removeTokenAccounts() {
        users.deleteAllById(tokenAccounts);
    }

    @BeforeEach
    void requireIsolatedTestDatabase() throws SQLException {
        try (var connection = dataSource.getConnection();
                var query = connection.createStatement();
                var result = query.executeQuery("select current_database()")) {
            assertTrue(result.next());
            assertTrue(result.getString(1).endsWith("_test"), "Use a dedicated *_test database");
        }
    }

    @Test
    void migrationsAreValidAndNotReapplied() {
        assertDoesNotThrow(() -> flyway.validate());
        assertEquals(19, flyway.info().applied().length);
        assertEquals(0, flyway.migrate().migrationsExecuted);
    }

    @Test
    void jpaRoundTripsUuidNamedEnumCitextAndJsonPreferences() {
        User saved =
                users.saveAndFlush(
                        User.builder()
                                .email("Case-" + UUID.randomUUID() + "@officehours.test")
                                .fullName("Test Student")
                                .passwordHash("test-hash")
                                .role(UserRole.STUDENT)
                                .build());
        try {
            User read =
                    users.findByEmailIgnoreCase(saved.getEmail().toUpperCase(Locale.ROOT))
                            .orElseThrow();
            assertEquals(saved.getId(), read.getId());
            assertEquals(UserRole.STUDENT, read.getRole());
            assertTrue(read.getNotificationPrefs().isBookingConfirmed());
            assertNotNull(read.getCreatedAt());
        } finally {
            users.deleteById(saved.getId());
        }
    }

    @Test
    @Transactional
    void devSeedCreatesThreeRolesAndIsIdempotentWithoutResettingPasswords() {
        long before = users.count();
        var seed =
                new DevDataSeeder(
                        users,
                        lecturerProfiles,
                        semesters,
                        passwords,
                        "foundation-dev-fixture-only");
        seed.run(new DefaultApplicationArguments());
        User lecturer = users.findByEmailIgnoreCase("lecturer@officehours.test").orElseThrow();
        String originalHash = lecturer.getPasswordHash();
        assertEquals(UserRole.LECTURER, lecturer.getRole());
        assertTrue(lecturerProfiles.existsById(lecturer.getId()));
        assertTrue(passwords.matches("foundation-dev-fixture-only", originalHash));
        assertEquals(before + 3, users.count());
        seed.run(new DefaultApplicationArguments());
        assertEquals(before + 3, users.count());
        assertEquals(
                originalHash, users.findById(lecturer.getId()).orElseThrow().getPasswordHash());
    }

    @Test
    void securityValidationAndBusinessErrorsUseOneWireShape() throws Exception {
        var unauth = request("GET", "/users/me", null, null);
        assertEquals(401, unauth.statusCode());
        assertTrue(
                unauth.headers()
                        .firstValue("Content-Type")
                        .orElse("")
                        .contains("application/problem+json"));
        assertTrue(unauth.headers().firstValue("WWW-Authenticate").isPresent());
        var problem = mapper.readValue(unauth.body(), ApiProblem.class);
        assertEquals(3001, problem.getCode());
        assertEquals("/api/v1/users/me", problem.getPath());
        assertNotNull(problem.getTimestamp());
        assertEquals(401, request("GET", "/users/me", "not-a-jwt", null).statusCode());
        assertEquals(403, request("GET", "/actuator/info", token("STUDENT"), null).statusCode());
        assertEquals(200, request("GET", "/actuator/health", null, null).statusCode());
        assertEquals(400, request("POST", "/auth/login", null, "{}").statusCode());
        var validation = request("POST", "/foundation-probe/validate", token("STUDENT"), "{}");
        assertEquals(400, validation.statusCode());
        var tree = mapper.readTree(validation.body());
        assertEquals("VALIDATION_FAILED", tree.get("error").asString());
        assertEquals(2, tree.get("details").get("errors").size());
        assertTrue(tree.get("details").get("errors").get(0).has("code"));
        assertEquals(
                400,
                request("POST", "/foundation-probe/validate", token("STUDENT"), "{").statusCode());
        var conflict = request("GET", "/foundation-probe/conflict", token("STUDENT"), null);
        assertEquals(409, conflict.statusCode());
        assertTrue(
                mapper.readTree(conflict.body())
                        .get("details")
                        .get("waitlistAvailable")
                        .asBoolean());
        var unexpected = request("GET", "/foundation-probe/unexpected", token("STUDENT"), null);
        assertEquals(500, unexpected.statusCode());
        assertFalse(unexpected.body().contains("private-diagnostic"));
    }

    @Test
    void corsAllowsConfiguredOriginAndIdempotencyHeader() throws Exception {
        var req =
                HttpRequest.newBuilder(URI.create(base() + "/bookings"))
                        .method("OPTIONS", HttpRequest.BodyPublishers.noBody())
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "Content-Type,Idempotency-Key")
                        .build();
        var result = client.send(req, HttpResponse.BodyHandlers.ofString());
        assertEquals(200, result.statusCode());
        assertEquals(
                "http://localhost:3000",
                result.headers().firstValue("Access-Control-Allow-Origin").orElseThrow());
    }

    @Test
    void dedupOneActiveSemesterAndBookedIntervalImmutability() throws Exception {
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try {
                var f = fixture(connection);
                execute(
                        connection,
                        "insert into"
                            + " schedule_entries(user_id,semester_id,title,day_of_week,start_time,end_time,subject_code,source)"
                            + " values (?,?, 'Manual',1,'09:00','10:00',null,'MANUAL')",
                        f.getStudent(),
                        f.getSemester());
                expectSqlState(
                        connection,
                        "23505",
                        () ->
                                execute(
                                        connection,
                                        "insert into"
                                            + " schedule_entries(user_id,semester_id,title,day_of_week,start_time,end_time,subject_code)"
                                            + " values (?,?, 'Duplicate',1,'09:00','10:00',null)",
                                        f.getStudent(),
                                        f.getSemester()));
                execute(
                        connection,
                        "update semesters set is_active=true where id=?",
                        f.getSemester());
                expectSqlState(
                        connection,
                        "23505",
                        () ->
                                execute(
                                        connection,
                                        "insert into semesters(name,start_date,end_date,is_active)"
                                                + " values"
                                                + " ('Another','2026-08-01','2026-12-31',true)"));
                UUID booking = booking(connection, f, f.getStudent());
                assertEquals(
                        f.getLecturer().toString(),
                        scalar(
                                connection,
                                "select lecturer_id::text from bookings where id=?",
                                booking));
                expectSqlState(
                        connection,
                        "23514",
                        () ->
                                execute(
                                        connection,
                                        "update slots set start_at=start_at+interval '1 minute'"
                                                + " where id=?",
                                        f.getSlot()));
                expectSqlState(
                        connection,
                        "23514",
                        () ->
                                execute(
                                        connection,
                                        "update bookings set time_range=tstzrange('2026-11-01"
                                                + " 00:00Z','2026-11-01 01:00Z') where id=?",
                                        booking));
            } finally {
                connection.rollback();
            }
        }
    }

    @Test
    void concurrentConfirmationsAllowExactlyOneWinner() throws Exception {
        Fixture fixture;
        UUID other;
        UUID first;
        UUID second;
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            fixture = fixture(connection);
            other = student(connection);
            first = booking(connection, fixture, fixture.getStudent());
            second = booking(connection, fixture, other);
            connection.commit();
        }
        var pool = Executors.newFixedThreadPool(2);
        var ready = new CountDownLatch(2);
        var start = new CountDownLatch(1);
        try {
            var one = pool.submit(() -> confirm(first, ready, start));
            var two = pool.submit(() -> confirm(second, ready, start));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            var outcomes = List.of(one.get(20, TimeUnit.SECONDS), two.get(20, TimeUnit.SECONDS));
            assertEquals(1, outcomes.stream().filter("OK"::equals).count());
            assertEquals(1, outcomes.stream().filter("23P01"::equals).count());
        } finally {
            pool.shutdownNow();
            try (var connection = dataSource.getConnection()) {
                execute(connection, "delete from bookings where slot_id=?", fixture.getSlot());
                execute(connection, "delete from slots where id=?", fixture.getSlot());
                execute(connection, "delete from semesters where id=?", fixture.getSemester());
                execute(
                        connection,
                        "delete from users where id in (?,?,?)",
                        fixture.getStudent(),
                        fixture.getLecturer(),
                        other);
            }
        }
    }

    private String confirm(UUID id, CountDownLatch ready, CountDownLatch start) throws Exception {
        try (var connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            execute(connection, "set local statement_timeout = '10s'");
            ready.countDown();
            assertTrue(start.await(10, TimeUnit.SECONDS));
            try {
                execute(connection, "update bookings set status='CONFIRMED' where id=?", id);
                connection.commit();
                return "OK";
            } catch (SQLException error) {
                connection.rollback();
                return error.getSQLState();
            }
        }
    }

    private Fixture fixture(Connection connection) throws SQLException {
        UUID student = student(connection),
                lecturer = UUID.randomUUID(),
                semester = UUID.randomUUID(),
                slot = UUID.randomUUID();
        execute(
                connection,
                "insert into users(id,email,password_hash,full_name,role) values"
                        + " (?,?,'hash','Lecturer','LECTURER')",
                lecturer,
                lecturer + "@officehours.test");
        execute(
                connection,
                "insert into semesters(id,name,start_date,end_date) values"
                        + " (?,'Test','2026-08-01','2026-12-31')",
                semester);
        execute(
                connection,
                "insert into slots(id,lecturer_id,start_at,end_at) values (?,?,'2026-11-02"
                        + " 02:00Z','2026-11-02 02:30Z')",
                slot,
                lecturer);
        return new Fixture(student, lecturer, semester, slot);
    }

    private UUID student(Connection connection) throws SQLException {
        UUID id = UUID.randomUUID();
        execute(
                connection,
                "insert into users(id,email,password_hash,full_name,role) values"
                        + " (?,?,'hash','Student','STUDENT')",
                id,
                id + "@officehours.test");
        return id;
    }

    private UUID booking(Connection connection, Fixture f, UUID student) throws SQLException {
        UUID id = UUID.randomUUID();
        execute(
                connection,
                "insert into bookings(id,slot_id,student_id,semester_id) values (?,?,?,?)",
                id,
                f.getSlot(),
                student,
                f.getSemester());
        return id;
    }

    private void expectSqlState(Connection connection, String state, SqlAction action)
            throws Exception {
        Savepoint savepoint = connection.setSavepoint();
        SQLException error = assertThrows(SQLException.class, action::run);
        assertEquals(state, error.getSQLState());
        connection.rollback(savepoint);
    }

    private void execute(Connection connection, String sql, Object... args) throws SQLException {
        try (var query = connection.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) query.setObject(i + 1, args[i]);
            query.executeUpdate();
        }
    }

    private String scalar(Connection connection, String sql, Object... args) throws SQLException {
        try (var query = connection.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) query.setObject(i + 1, args[i]);
            try (var result = query.executeQuery()) {
                assertTrue(result.next());
                return result.getString(1);
            }
        }
    }

    private HttpResponse<String> request(String method, String path, String token, String body)
            throws Exception {
        var builder =
                HttpRequest.newBuilder(URI.create(base() + path))
                        .header("Content-Type", "application/json");
        if (token != null) builder.header("Authorization", "Bearer " + token);
        return client.send(
                builder.method(
                                method,
                                body == null
                                        ? HttpRequest.BodyPublishers.noBody()
                                        : HttpRequest.BodyPublishers.ofString(body))
                        .build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private String base() {
        return "http://localhost:" + port + "/api/v1";
    }

    private String token(String role) {
        User account =
                users.saveAndFlush(
                        User.builder()
                                .email(UUID.randomUUID() + "@foundation.test")
                                .fullName("Foundation probe")
                                .passwordHash("test-hash")
                                .role(UserRole.valueOf(role))
                                .build());
        tokenAccounts.add(account.getId());
        return encoder.encode(
                        JwtEncoderParameters.from(
                                JwsHeader.with(MacAlgorithm.HS256).build(),
                                JwtClaimsSet.builder()
                                        .issuer("officehours")
                                        .audience(List.of("officehours-bff"))
                                        .subject(account.getId().toString())
                                        .issuedAt(Instant.now())
                                        .expiresAt(Instant.now().plusSeconds(900))
                                        .claim("role", role)
                                        .claim("ver", account.getAuthVersion())
                                        .build()))
                .getTokenValue();
    }

    @Getter
    @AllArgsConstructor
    private static class Fixture {
        private final UUID student;

        private final UUID lecturer;

        private final UUID semester;

        private final UUID slot;
    }

    private interface SqlAction {
        void run() throws SQLException;
    }

    @Getter
    @Setter
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Input {
        @NotBlank private String name;

        @NotBlank private String email;
    }

    @TestConfiguration
    static class ProbeConfiguration {
        @Bean
        ProbeController probeController() {
            return new ProbeController();
        }
    }

    @RestController
    @RequestMapping("/foundation-probe")
    static class ProbeController {
        @PostMapping("/validate")
        Input validate(@Valid @RequestBody Input input) {
            return input;
        }

        @GetMapping("/conflict")
        void conflict() {
            throw new AppException(
                    BookingError.SLOT_ALREADY_CONFIRMED, Map.of("waitlistAvailable", true));
        }

        @GetMapping("/unexpected")
        void unexpected() {
            throw new IllegalStateException("private-diagnostic");
        }
    }
}
