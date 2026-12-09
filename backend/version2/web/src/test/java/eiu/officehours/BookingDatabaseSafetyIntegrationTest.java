package eiu.officehours;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.bind.annotation.*;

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
@Import(BookingDatabaseSafetyIntegrationTest.UnsafeController.class)
class BookingDatabaseSafetyIntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired JwtEncoder encoder;
    @LocalServerPort int port;
    UUID semester, teacher1, teacher2, student1, student2, member;
    List<UUID> users;

    @BeforeEach
    void seed() {
        teacher1 = user("LECTURER");
        teacher2 = user("LECTURER");
        student1 = user("STUDENT");
        student2 = user("STUDENT");
        member = user("STUDENT");
        users = List.of(teacher1, teacher2, student1, student2, member);
        semester = UUID.randomUUID();
        jdbc.update(
                "insert into semesters(id,name,start_date,end_date)values(?,'DB guard"
                        + " test','2027-01-01','2027-12-31')",
                semester);
    }

    @AfterEach
    void cleanup() {
        jdbc.update("delete from bookings where semester_id=?", semester);
        jdbc.update("delete from slots where lecturer_id in (?,?)", teacher1, teacher2);
        jdbc.update("delete from semesters where id=?", semester);
        for (UUID id : users) jdbc.update("delete from users where id=?", id);
    }

    UUID user(String role) {
        UUID id = UUID.randomUUID();
        jdbc.update(
                "insert into users(id,email,password_hash,full_name,role)values(?,?,'unused','DB"
                        + " safety',cast(? as user_role))",
                id,
                id + "@db.test",
                role);
        return id;
    }

    UUID booking(UUID teacher, UUID student, int minutes) {
        UUID slot = UUID.randomUUID(), booking = UUID.randomUUID();
        Instant start = Instant.parse("2027-06-01T03:00:00Z").plusSeconds(minutes * 60L);
        jdbc.update(
                "insert into slots(id,lecturer_id,start_at,end_at)values(?,?,?,?)",
                slot,
                teacher,
                Timestamp.from(start),
                Timestamp.from(start.plusSeconds(1800)));
        jdbc.update(
                "insert into bookings(id,slot_id,student_id,semester_id)values(?,?,?,?)",
                booking,
                slot,
                student,
                semester);
        return booking;
    }

    void confirm(UUID id) {
        jdbc.update("update bookings set status='CONFIRMED' where id=?", id);
    }

    void exclusion(Runnable work) {
        RuntimeException error = assertThrows(RuntimeException.class, work::run);
        Throwable cause = error;
        while (cause != null && !(cause instanceof SQLException)) cause = cause.getCause();
        assertNotNull(cause);
        assertEquals("23P01", ((SQLException) cause).getSQLState());
    }

    @Test
    void studentCannotConfirmOverlappingDifferentLecturers() {
        UUID first = booking(teacher1, student1, 0), second = booking(teacher2, student1, 0);
        confirm(first);
        exclusion(() -> confirm(second));
        assertEquals(
                "PENDING",
                jdbc.queryForObject(
                        "select status::text from bookings where id=?", String.class, second));
    }

    @Test
    void groupMemberCannotAttendTwoAppointments() {
        UUID first = booking(teacher1, student1, 0), second = booking(teacher2, student2, 0);
        for (UUID b : List.of(first, second))
            jdbc.update(
                    "insert into booking_participants(booking_id,student_id)values(?,?)",
                    b,
                    member);
        confirm(first);
        exclusion(() -> confirm(second));
    }

    @Test
    void addingBusyMemberToConfirmedGroupRollsBack() {
        UUID first = booking(teacher1, student1, 0), second = booking(teacher2, student2, 0);
        confirm(first);
        confirm(second);
        exclusion(
                () ->
                        jdbc.update(
                                "insert into"
                                        + " booking_participants(booking_id,student_id)values(?,?)",
                                second,
                                student1));
        assertEquals(
                0,
                jdbc.queryForObject(
                        "select count(*) from booking_participants where booking_id=?",
                        Integer.class,
                        second));
    }

    @Test
    void adjacentIntervalsAreAllowed() {
        UUID first = booking(teacher1, student1, 0), second = booking(teacher2, student1, 30);
        confirm(first);
        confirm(second);
        assertEquals(
                2,
                jdbc.queryForObject(
                        "select count(*) from booking_commitments where user_id=?",
                        Integer.class,
                        student1));
    }

    @Test
    void cancellationReleasesCommitment() {
        UUID first = booking(teacher1, student1, 0), second = booking(teacher2, student1, 0);
        confirm(first);
        jdbc.update("update bookings set status='CANCELLED' where id=?", first);
        confirm(second);
        assertEquals(
                1,
                jdbc.queryForObject(
                        "select count(*) from booking_commitments where user_id=?",
                        Integer.class,
                        student1));
    }

    @Test
    void memberRemovalReleasesOnlyThatMembersCommitment() {
        UUID first = booking(teacher1, student1, 0), second = booking(teacher2, member, 0);
        jdbc.update(
                "insert into booking_participants(booking_id,student_id)values(?,?)",
                first,
                member);
        confirm(first);
        jdbc.update(
                "delete from booking_participants where booking_id=? and student_id=?",
                first,
                member);
        confirm(second);
        assertEquals(
                2,
                jdbc.queryForObject(
                        "select count(*) from booking_commitments where booking_id=?",
                        Integer.class,
                        first));
    }

    @Test
    void concurrentTransactionsHaveOneWinner() throws Exception {
        UUID a = booking(teacher1, student1, 0), b = booking(teacher2, student1, 0);
        CountDownLatch ready = new CountDownLatch(2), go = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<String> one = pool.submit(() -> race(a, ready, go)),
                    two = pool.submit(() -> race(b, ready, go));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            go.countDown();
            List<String> outcomes =
                    List.of(one.get(15, TimeUnit.SECONDS), two.get(15, TimeUnit.SECONDS));
            assertEquals(1, outcomes.stream().filter("OK"::equals).count());
            assertEquals(1, outcomes.stream().filter("23P01"::equals).count());
        } finally {
            go.countDown();
            pool.shutdownNow();
        }
    }

    String race(UUID id, CountDownLatch ready, CountDownLatch go) throws Exception {
        try (Connection connection = dataSource.getConnection()) {
            connection.setAutoCommit(false);
            try (Statement timeout = connection.createStatement()) {
                timeout.execute("set local statement_timeout='10s'");
            }
            ready.countDown();
            assertTrue(go.await(10, TimeUnit.SECONDS));
            try (PreparedStatement statement =
                    connection.prepareStatement(
                            "update bookings set status='CONFIRMED' where id=?")) {
                statement.setObject(1, id);
                statement.executeUpdate();
                connection.commit();
                return "OK";
            } catch (SQLException error) {
                connection.rollback();
                return error.getSQLState();
            }
        }
    }

    @Test
    void actualPostgresExclusionBecomesHttp409WithoutSqlLeak() throws Exception {
        UUID first = booking(teacher1, student1, 0), second = booking(teacher2, student1, 0);
        confirm(first);
        Instant now = Instant.now();
        String jwt =
                encoder.encode(
                                JwtEncoderParameters.from(
                                        JwsHeader.with(MacAlgorithm.HS256).build(),
                                        JwtClaimsSet.builder()
                                                .issuer("officehours")
                                                .audience(List.of("officehours-bff"))
                                                .subject(teacher2.toString())
                                                .issuedAt(now)
                                                .expiresAt(now.plusSeconds(300))
                                                .claim("role", "LECTURER")
                                                .claim("ver", 0)
                                                .build()))
                        .getTokenValue();
        HttpResponse<String> response =
                HttpClient.newHttpClient()
                        .send(
                                HttpRequest.newBuilder(
                                                URI.create(
                                                        "http://localhost:"
                                                                + port
                                                                + "/api/v1/db-test/confirm/"
                                                                + second))
                                        .header("Authorization", "Bearer " + jwt)
                                        .POST(HttpRequest.BodyPublishers.noBody())
                                        .build(),
                                HttpResponse.BodyHandlers.ofString());
        assertEquals(409, response.statusCode());
        assertTrue(response.body().contains("9012"));
        assertTrue(response.body().contains("BOOKING_TIME_CONFLICT"));
        assertFalse(response.body().contains("23P01"));
        assertFalse(response.body().contains("constraint"));
        assertFalse(response.body().contains(student1.toString()));
    }

    // Only this test context imports the unsafe route: it proves the database-to-HTTP path.
    @RestController
    public static class UnsafeController {
        private final JdbcTemplate jdbc;

        public UnsafeController(JdbcTemplate jdbc) {
            this.jdbc = jdbc;
        }

        @PostMapping("/db-test/confirm/{id}")
        public void confirm(@PathVariable UUID id) {
            jdbc.update("update bookings set status='CONFIRMED' where id=?", id);
        }
    }
}
