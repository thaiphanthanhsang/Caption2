package eiu.officehours.web;

import static org.junit.jupiter.api.Assertions.*;

import com.nimbusds.jose.jwk.source.ImmutableSecret;

import eiu.officehours.application.booking.*;
import eiu.officehours.application.booking.port.BookingGateway;
import eiu.officehours.domain.booking.*;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;

import javax.crypto.spec.SecretKeySpec;
import javax.sql.DataSource;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
            "spring.datasource.url=jdbc:postgresql://127.0.0.1:25434/officehours_v2_test",
            "spring.datasource.username=officehours_test",
            "spring.datasource.password=officehours_test",
            "app.jwt.secret-key=clean-test-secret-with-at-least-32-bytes",
            "app.notifications.jobs-enabled=false",
            "app.waitlist.jobs-enabled=false"
        })
@Import(ConfirmationIntegrationTest.RaceHookConfiguration.class)
class ConfirmationIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @LocalServerPort int port;
    @Autowired RaceHook hook;

    static class RaceHook {
        final AtomicReference<UUID> booking = new AtomicReference<>();
    }

    @TestConfiguration
    static class RaceHookConfiguration {
        @Bean
        RaceHook raceHook() {
            return new RaceHook();
        }

        @Bean
        @Primary
        BookingGateway intercepted(
                @Qualifier("gateway") BookingGateway delegate,
                RaceHook hook,
                DataSource dataSource) {
            return new BookingGateway() {
                public ConfirmationContext lock(Identity identity, UUID id, Instant now) {
                    ConfirmationContext context = delegate.lock(identity, id, now);
                    UUID raw = hook.booking.getAndSet(null);
                    if (raw != null)
                        try (Connection connection = dataSource.getConnection();
                                PreparedStatement statement =
                                        connection.prepareStatement(
                                                "update bookings set status='CONFIRMED' where"
                                                        + " id=?")) {
                            // Simulate a direct SQL writer after the application pre-check, outside
                            // its locks.
                            statement.setObject(1, raw);
                            statement.executeUpdate();
                        } catch (SQLException error) {
                            throw new IllegalStateException(error);
                        }
                    return context;
                }

                public void save(
                        BookingConfirmation b, Actor a, String action, String reason, Instant now) {
                    delegate.save(b, a, action, reason, now);
                }

                public void markSlotFull(UUID id) {
                    delegate.markSlotFull(id);
                }

                public Map<String, Object> view(UUID id) {
                    return delegate.view(id);
                }

                public void publish(BookingConfirmation b, Actor a, Instant now) {
                    delegate.publish(b, a, now);
                }
            };
        }
    }

    UUID semester, t1, t2, s1, s2;

    @BeforeEach
    void seed() {
        t1 = user("LECTURER");
        t2 = user("LECTURER");
        s1 = user("STUDENT");
        s2 = user("STUDENT");
        semester = UUID.randomUUID();
        jdbc.update(
                "insert into semesters(id,name,start_date,end_date)values(?,'V2"
                        + " test','2027-01-01','2027-12-31')",
                semester);
    }

    @AfterEach
    void cleanup() {
        hook.booking.set(null);
        jdbc.update("delete from notifications where user_id in (?,?,?,?)", t1, t2, s1, s2);
        jdbc.update("delete from bookings where semester_id=?", semester);
        jdbc.update("delete from slots where lecturer_id in (?,?)", t1, t2);
        jdbc.update("delete from semesters where id=?", semester);
        for (UUID u : List.of(t1, t2, s1, s2)) jdbc.update("delete from users where id=?", u);
    }

    UUID user(String role) {
        UUID id = UUID.randomUUID();
        jdbc.update(
                "insert into users(id,email,password_hash,full_name,role)values(?,?,'unused','V2"
                        + " test',cast(? as user_role))",
                id,
                id + "@v2.test",
                role);
        return id;
    }

    UUID booking(UUID teacher, UUID student) {
        UUID slot = UUID.randomUUID();
        Instant start = Instant.parse("2027-06-01T03:00:00Z");
        jdbc.update(
                "insert into slots(id,lecturer_id,start_at,end_at)values(?,?,?,?)",
                slot,
                teacher,
                Timestamp.from(start),
                Timestamp.from(start.plusSeconds(1800)));
        return request(slot, student);
    }

    UUID request(UUID slot, UUID student) {
        UUID id = UUID.randomUUID();
        jdbc.update(
                "insert into bookings(id,slot_id,student_id,semester_id)values(?,?,?,?)",
                id,
                slot,
                student,
                semester);
        return id;
    }

    String token(UUID user, String role) {
        Instant now = Instant.now();
        return new NimbusJwtEncoder(
                        new ImmutableSecret<>(
                                new SecretKeySpec(
                                        "clean-test-secret-with-at-least-32-bytes"
                                                .getBytes(StandardCharsets.UTF_8),
                                        "HmacSHA256")))
                .encode(
                        JwtEncoderParameters.from(
                                JwsHeader.with(MacAlgorithm.HS256).build(),
                                JwtClaimsSet.builder()
                                        .issuer("officehours")
                                        .audience(List.of("officehours-bff"))
                                        .subject(user.toString())
                                        .issuedAt(now)
                                        .expiresAt(now.plusSeconds(300))
                                        .claim("role", role)
                                        .claim("ver", 0)
                                        .build()))
                .getTokenValue();
    }

    HttpResponse<String> confirm(UUID booking, UUID teacher, String role) throws Exception {
        return HttpClient.newHttpClient()
                .send(
                        HttpRequest.newBuilder(
                                        URI.create(
                                                "http://127.0.0.1:"
                                                        + port
                                                        + "/api/v1/bookings/"
                                                        + booking
                                                        + "/confirm"))
                                .header("Authorization", "Bearer " + token(teacher, role))
                                .header("Content-Type", "application/json")
                                .POST(HttpRequest.BodyPublishers.ofString("{}"))
                                .build(),
                        HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void confirmsAndAtomicallyDeclinesCompetitorsWithAuditAndOutbox() throws Exception {
        UUID first = booking(t1, s1),
                slot =
                        jdbc.queryForObject(
                                "select slot_id from bookings where id=?", UUID.class, first),
                loser = request(slot, s2);
        HttpResponse<String> response = confirm(first, t1, "LECTURER");
        assertEquals(200, response.statusCode(), response.body());
        assertTrue(response.body().contains("CONFIRMED"));
        assertEquals(
                "DECLINED",
                jdbc.queryForObject(
                        "select status::text from bookings where id=?", String.class, loser));
        assertEquals(
                2,
                jdbc.queryForObject(
                        "select count(*) from booking_commitments where booking_id=?",
                        Integer.class,
                        first));
        assertEquals(
                2,
                jdbc.queryForObject(
                        "select count(*) from booking_events where booking_id in (?,?)",
                        Integer.class,
                        first,
                        loser));
        assertEquals(
                2,
                jdbc.queryForObject(
                        "select count(*) from notification_deliveries where user_id in (?,?)",
                        Integer.class,
                        s1,
                        s2));
    }

    @Test
    void concurrentConfirmsForOneStudentHaveOneWinner() throws Exception {
        UUID a = booking(t1, s1), b = booking(t2, s1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<HttpResponse<String>> one = pool.submit(() -> confirm(a, t1, "LECTURER")),
                    two = pool.submit(() -> confirm(b, t2, "LECTURER"));
            List<Integer> codes =
                    new ArrayList<>(
                            List.of(
                                    one.get(20, TimeUnit.SECONDS).statusCode(),
                                    two.get(20, TimeUnit.SECONDS).statusCode()));
            Collections.sort(codes);
            assertEquals(List.of(200, 409), codes);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void groupMemberConflictReturns409() throws Exception {
        UUID first = booking(t1, s1), second = booking(t2, s2);
        jdbc.update(
                "update slots set capacity=2 where id=(select slot_id from bookings where id=?)",
                second);
        jdbc.update("update bookings set is_group=true where id=?", second);
        jdbc.update(
                "insert into booking_participants(booking_id,student_id)values(?,?)", second, s1);
        assertEquals(200, confirm(first, t1, "LECTURER").statusCode());
        HttpResponse<String> conflict = confirm(second, t2, "LECTURER");
        assertEquals(409, conflict.statusCode(), conflict.body());
        assertTrue(conflict.body().contains("9012"));
    }

    @Test
    void revokedRoleAndForeignOwnerAreRejected() throws Exception {
        UUID b = booking(t1, s1);
        assertEquals(403, confirm(b, t2, "LECTURER").statusCode());
        jdbc.update("update users set auth_version=auth_version+1 where id=?", t1);
        assertEquals(401, confirm(b, t1, "LECTURER").statusCode());
        assertEquals(
                "PENDING",
                jdbc.queryForObject(
                        "select status::text from bookings where id=?", String.class, b));
    }

    @Test
    void persistenceFailureRollsBackConfirmationAndOutbox() throws Exception {
        UUID b = booking(t1, s1);
        jdbc.execute(
                "create function fail_v2_outbox() returns trigger language plpgsql as $$begin raise"
                        + " exception 'forced outbox failure';end;$$");
        jdbc.execute(
                "create trigger v2_test_failure before insert on notification_deliveries for each"
                        + " row execute function fail_v2_outbox()");
        try {
            assertEquals(500, confirm(b, t1, "LECTURER").statusCode());
            assertEquals(
                    "PENDING",
                    jdbc.queryForObject(
                            "select status::text from bookings where id=?", String.class, b));
            assertEquals(
                    0,
                    jdbc.queryForObject(
                            "select count(*) from booking_commitments where booking_id=?",
                            Integer.class,
                            b));
            assertEquals(
                    0,
                    jdbc.queryForObject(
                            "select count(*) from booking_events where booking_id=?",
                            Integer.class,
                            b));
        } finally {
            jdbc.execute("drop trigger v2_test_failure on notification_deliveries");
            jdbc.execute("drop function fail_v2_outbox()");
        }
    }

    @Test
    void actualPostgresRaceBecomes409ThroughInfrastructureApplicationAndWeb() throws Exception {
        UUID target = booking(t1, s1), outside = booking(t2, s1);
        hook.booking.set(outside);
        HttpResponse<String> result = confirm(target, t1, "LECTURER");
        assertEquals(409, result.statusCode(), result.body());
        assertTrue(result.body().contains("9012"));
        assertFalse(result.body().contains("23P01"));
        assertFalse(result.body().contains("constraint"));
        assertEquals(
                "PENDING",
                jdbc.queryForObject(
                        "select status::text from bookings where id=?", String.class, target));
        assertEquals(
                "CONFIRMED",
                jdbc.queryForObject(
                        "select status::text from bookings where id=?", String.class, outside));
    }
}
