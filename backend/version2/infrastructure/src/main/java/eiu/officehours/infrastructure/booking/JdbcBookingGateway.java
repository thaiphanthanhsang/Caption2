package eiu.officehours.infrastructure.booking;

import eiu.officehours.application.booking.*;
import eiu.officehours.application.booking.port.BookingGateway;
import eiu.officehours.domain.booking.*;
import eiu.officehours.domain.error.*;
import eiu.officehours.domain.error.categories.*;

import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

import tools.jackson.databind.ObjectMapper;

import java.sql.*;
import java.time.*;
import java.util.*;

public class JdbcBookingGateway implements BookingGateway {
    private final NamedParameterJdbcTemplate jdbc;
    private final ObjectMapper json;
    private final Clock clock;
    private final ZoneId zone;

    public JdbcBookingGateway(
            NamedParameterJdbcTemplate jdbc, ObjectMapper json, Clock clock, ZoneId zone) {
        this.jdbc = jdbc;
        this.json = json;
        this.clock = clock;
        this.zone = zone;
    }

    private static final String READ =
            """
            select b.*,s.start_at,s.end_at,s.status::text slot_status,s.capacity,s.published,s.exception_id,
             s.meeting_url slot_meeting_url,l.full_name lecturer_name,l.department,l.is_active lecturer_active,l.role::text lecturer_role,
             u.full_name student_name,m.start_date,m.end_date
            from bookings b join slots s on s.id=b.slot_id join users l on l.id=b.lecturer_id
            join users u on u.id=b.student_id join semesters m on m.id=b.semester_id where b.id=:id
            """;

    private Map<String, Object> row(UUID id) {
        List<Map<String, Object>> rows = jdbc.queryForList(READ, Map.of("id", id));
        if (rows.isEmpty()) throw new AppException(BookingError.BOOKING_NOT_FOUND);
        return rows.get(0);
    }

    private UUID uuid(Map<String, Object> row, String key) {
        return (UUID) row.get(key);
    }

    private Instant instant(Map<String, Object> row, String key) {
        Object v = row.get(key);
        return v == null ? null : ((Timestamp) v).toInstant();
    }

    private BookingConfirmation booking(Map<String, Object> r) {
        return new BookingConfirmation(
                uuid(r, "id"),
                uuid(r, "slot_id"),
                uuid(r, "student_id"),
                uuid(r, "lecturer_id"),
                uuid(r, "semester_id"),
                r.get("status").toString(),
                instant(r, "start_at"),
                instant(r, "end_at"));
    }

    private Set<UUID> students(UUID id) {
        return new HashSet<>(
                jdbc.queryForList(
                        "select student_id from bookings where id=:id union select student_id from"
                                + " booking_participants where booking_id=:id",
                        Map.of("id", id),
                        UUID.class));
    }

    private Set<UUID> affected(Map<String, Object> r, UUID actor) {
        Set<UUID> ids = new HashSet<>();
        ids.add(actor);
        ids.add(uuid(r, "lecturer_id"));
        List<UUID> bookings =
                jdbc.queryForList(
                        "select id from bookings where slot_id=:slot and (status='PENDING' or"
                                + " id=:id)",
                        Map.of("slot", r.get("slot_id"), "id", r.get("id")),
                        UUID.class);
        for (UUID id : bookings) ids.addAll(students(id));
        return ids;
    }

    public ConfirmationContext lock(Identity identity, UUID id, Instant ignored) {
        Map<String, Object> first = row(id);
        Set<UUID> locked = affected(first, identity.getId());
        // CẦN GIỮ: giống V1, user UUID theo thứ tự string -> catalog -> slot -> bookings.
        for (UUID user : locked.stream().sorted(Comparator.comparing(UUID::toString)).toList())
            jdbc.queryForList(
                    "select id from users where id=:id for no key update", Map.of("id", user));
        List<Map<String, Object>> users =
                jdbc.queryForList(
                        "select * from users where id=:id", Map.of("id", identity.getId()));
        Instant now = clock.instant();
        if (users.isEmpty()) throw new AppException(AuthError.UNAUTHENTICATED);
        Map<String, Object> user = users.get(0);
        if (!Boolean.TRUE.equals(user.get("is_active"))
                || !user.get("role").toString().equals(identity.getRole())
                || ((Number) user.get("auth_version")).longValue() != identity.getVersion()
                || !identity.getExpiresAt().isAfter(now))
            throw new AppException(AuthError.UNAUTHENTICATED);
        jdbc.getJdbcTemplate().execute("select pg_advisory_xact_lock_shared(704002027)");
        jdbc.queryForList(
                "select id from slots where id=:id for update", Map.of("id", first.get("slot_id")));
        jdbc.queryForList(
                "select id from bookings where slot_id=:slot and (status='PENDING' or id=:id) order"
                        + " by id for update",
                Map.of("slot", first.get("slot_id"), "id", id));
        Map<String, Object> r = row(id);
        if (!locked.containsAll(affected(r, identity.getId())))
            throw new AppException(BookingError.BOOKING_CHANGED);
        Actor actor = new Actor(identity.getId(), identity.getRole());
        BookingConfirmation b = booking(r);
        Set<UUID> students = students(id);
        Map<String, Object> p = new HashMap<>();
        p.put("id", id);
        p.put("slot", b.getSlotId());
        p.put("users", students);
        p.put("start", Timestamp.from(b.getStartAt()));
        p.put("end", Timestamp.from(b.getEndAt()));
        p.put("now", Timestamp.from(now));
        p.put("lecturer", b.getLecturerId());
        p.put("zone", zone.getId());
        List<Participant> peopleState =
                jdbc.query(
                        "select id,role::text,is_active from users where id in (:users)",
                        p,
                        (rs, index) ->
                                new Participant(
                                        rs.getObject(1, UUID.class),
                                        rs.getString(2),
                                        rs.getBoolean(3)));
        boolean confirmed =
                exists(
                        "select exists(select 1 from bookings where slot_id=:slot and"
                                + " status='CONFIRMED' and id<>:id)",
                        p);
        boolean auto =
                exists(
                        "select exists(select 1 from booking_events where booking_id=:id and"
                                + " action='AUTO_DECLINED')",
                        p);
        boolean held =
                exists(
                        "select exists(select 1 from waitlist_entries where slot_id=:slot and"
                                + " status='OFFERED' and offer_expires_at>:now)",
                        p);
        Set<UUID> people = new HashSet<>(students);
        people.add(b.getLecturerId());
        p.put("people", people);
        boolean conflict =
                exists(
                        "select exists(select 1 from booking_commitments where user_id in (:people)"
                            + " and booking_id<>:id and time_range && tstzrange(:start,:end,'[)'))",
                        p);
        // Query facts from every applicable semester; the application/domain owns the decision.
        List<UUID> busyUsers =
                jdbc.queryForList(
                        """
                        select distinct e.user_id from schedule_entries e join semesters m on m.id=e.semester_id
                        cross join generate_series((cast(:start as timestamptz) at time zone :zone)::date,
                         (cast(:end as timestamptz) at time zone :zone)::date,interval '1 day') d
                        where e.user_id in (:people) and extract(isodow from d)=e.day_of_week
                         and d::date between m.start_date and m.end_date
                         and tstzrange((d::date+e.start_time) at time zone :zone,(d::date+e.end_time) at time zone :zone,'[)') && tstzrange(:start,:end,'[)')
                        """,
                        p,
                        UUID.class);
        boolean blocked =
                exists(
                        """
                        select exists(select 1 from availability_exceptions x where x.lecturer_id=:lecturer and x.type='BLOCK'
                         and tstzrange((x.exception_date+x.start_time) at time zone :zone,(x.exception_date+x.end_time) at time zone :zone,'[)') && tstzrange(:start,:end,'[)'))
                        """,
                        p);
        boolean added =
                r.get("exception_id") != null
                        && exists(
                                "select exists(select 1 from availability_exceptions where id=:id"
                                        + " and type='ADD')",
                                Map.of("id", r.get("exception_id")));
        LocalDate begin = ((java.sql.Date) r.get("start_date")).toLocalDate(),
                end = ((java.sql.Date) r.get("end_date")).toLocalDate();
        List<BookingConfirmation> competitors = new ArrayList<>();
        for (UUID other :
                jdbc.queryForList(
                        "select id from bookings where slot_id=:slot and status='PENDING' and"
                                + " id<>:id order by id",
                        p,
                        UUID.class)) competitors.add(booking(row(other)));
        ConfirmationFacts facts =
                ConfirmationFacts.builder()
                        .slotStatus(r.get("slot_status").toString())
                        .lecturerRole(r.get("lecturer_role").toString())
                        .lecturerActive(Boolean.TRUE.equals(r.get("lecturer_active")))
                        .capacity(((Number) r.get("capacity")).intValue())
                        .semesterStart(begin.atStartOfDay(zone).toInstant())
                        .semesterEnd(end.plusDays(1).atStartOfDay(zone).toInstant())
                        .students(peopleState)
                        .held(held)
                        .blocked(blocked)
                        .added(added)
                        .busy(busyUsers.contains(b.getLecturerId()))
                        .studentsBusy(busyUsers.stream().anyMatch(students::contains))
                        .timeConflict(conflict)
                        .alreadyConfirmed(confirmed)
                        .autoDeclined(auto)
                        .build();
        return new ConfirmationContext(actor, b, facts, competitors);
    }

    private boolean exists(String sql, Map<String, Object> args) {
        return Boolean.TRUE.equals(jdbc.queryForObject(sql, args, Boolean.class));
    }

    public void save(
            BookingConfirmation b, Actor actor, String action, String reason, Instant now) {
        Map<String, Object> p = new HashMap<>();
        p.put("id", b.getId());
        p.put("status", b.getStatus());
        p.put("now", Timestamp.from(now));
        p.put("reason", reason);
        p.put("actor", actor.getId());
        p.put("action", action);
        jdbc.update(
                "update bookings set status=cast(:status as booking_status),confirmed_at=case when"
                    + " :status='CONFIRMED' then :now else confirmed_at end,decline_reason=case"
                    + " when :status='DECLINED' then :reason else decline_reason end where id=:id",
                p);
        jdbc.update(
                "insert into"
                    + " booking_events(booking_id,actor_id,action,from_status,to_status,reason,occurred_at)"
                    + " values(:id,:actor,:action,'PENDING',cast(:status as"
                    + " booking_status),:reason,:now)",
                p);
    }

    public void markSlotFull(UUID slot) {
        jdbc.update("update slots set status='FULL' where id=:id", Map.of("id", slot));
    }

    public Map<String, Object> view(UUID id) {
        Map<String, Object> r = row(id), v = new LinkedHashMap<>();
        for (String key : List.of("id", "status", "topic")) v.put(key, r.get(key));
        for (String key : List.of("slot", "student", "lecturer", "semester"))
            v.put(key + "Id", r.get(key + "_id"));
        v.put("lecturerName", r.get("lecturer_name"));
        v.put("studentName", r.get("student_name"));
        v.put("department", r.get("department"));
        v.put("group", r.get("is_group"));
        v.put("recurringSeriesId", r.get("recurring_booking_id"));
        v.put("declineReason", r.get("decline_reason"));
        v.put(
                "meetingUrl",
                r.get("meeting_url") == null ? r.get("slot_meeting_url") : r.get("meeting_url"));
        for (String key : List.of("start", "end", "created", "confirmed", "cancelled"))
            v.put(key + "At", instant(r, key + "_at"));
        v.put(
                "participants",
                jdbc.queryForList(
                        "select u.id,u.full_name as name,u.email::text from users u join"
                            + " booking_participants p on p.student_id=u.id where p.booking_id=:id"
                            + " order by p.joined_at,u.id",
                        Map.of("id", id)));
        return v;
    }

    public void publish(BookingConfirmation b, Actor actor, Instant now) {
        Map<String, Object> r = row(b.getId());
        Set<UUID> recipients = students(b.getId());
        recipients.add(b.getLecturerId());
        recipients.remove(actor.getId());
        String type = "CONFIRMED".equals(b.getStatus()) ? "booking.confirmed" : "booking.declined";
        jdbc.getJdbcTemplate().execute("select pg_advisory_xact_lock(704002030)");
        for (UUID recipient : recipients) {
            if (!exists(
                    "select exists(select 1 from users where id=:id and is_active)",
                    Map.of("id", recipient))) continue;
            UUID notification = UUID.randomUUID();
            Map<String, Object> p = new HashMap<>();
            p.put("id", notification);
            p.put("user", recipient);
            p.put("type", type);
            p.put("now", Timestamp.from(now));
            p.put(
                    "payload",
                    json.writeValueAsString(
                            Map.of(
                                    "bookingId",
                                    b.getId(),
                                    "groupBooking",
                                    r.get("is_group"),
                                    "recipientIsLecturer",
                                    recipient.equals(b.getLecturerId()),
                                    "status",
                                    b.getStatus(),
                                    "lecturerName",
                                    r.get("lecturer_name"),
                                    "startAt",
                                    b.getStartAt().toString())));
            jdbc.update(
                    "insert into notifications(id,user_id,type,payload,created_at)"
                            + " values(:id,:user,:type,cast(:payload as jsonb),:now)",
                    p);
            p.put("key", "notification:" + notification);
            jdbc.update(
                    "insert into"
                        + " notification_deliveries(user_id,notification_id,kind,dedup_key,locale,created_at,next_attempt_at)"
                        + " values(:user,:id,'NOTIFICATION',:key,'en',:now,:now)",
                    p);
        }
    }
}
