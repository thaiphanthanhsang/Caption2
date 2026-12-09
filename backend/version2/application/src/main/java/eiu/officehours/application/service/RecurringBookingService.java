package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.RecurringCreateRequest;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import tools.jackson.databind.*;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.*;
import java.util.*;

@RequiredArgsConstructor
public class RecurringBookingService {
    private final RecurringBookingRepository series;
    private final UserRepository users;
    private final SlotRepository slots;
    private final BookingRepository bookings;
    private final BookingService bookingService;
    private final SemesterService semesters;
    private final ConflictService conflicts;
    private final DataAccess jdbc;
    private final ObjectMapper mapper;
    private final Clock clock;
    private final ZoneId institutionZone;

    @UnitOfWork
    public RecurringSeriesResponse create(
            AccessIdentity jwt, RecurringCreateRequest request, String key) {
        String hash = hash(request);
        validateKey(key);
        Map<UUID, User> locked = lockUsers(jwt, List.of(actorId(jwt), request.getLecturerId()));
        User actor = locked.get(actorId(jwt));
        if (actor.getRole() != UserRole.STUDENT) throw new AppException(AuthError.ACCESS_DENIED);
        if (key != null) {
            List<Map<String, Object>> saved =
                    jdbc.queryForList("RecurringBookingService.create.1", actor.getId(), key);
            if (!saved.isEmpty()) {
                if (!hash.equals(saved.get(0).get("request_hash")))
                    throw new AppException(BookingError.IDEMPOTENCY_KEY_REUSED);
                return mapper.readValue(
                        (String) saved.get(0).get("response_snapshot"),
                        RecurringSeriesResponse.class);
            }
        }
        User lecturer = locked.get(request.getLecturerId());
        if (!lecturer.isActive() || lecturer.getRole() != UserRole.LECTURER)
            throw new AppException(UserError.USER_NOT_FOUND);
        semesters.lockForScheduling();
        Semester semester = semesters.resolveSemester(request.getSemesterId());
        LocalTime start = LocalTime.parse(request.getStartTime()),
                end = LocalTime.parse(request.getEndTime());
        if (!end.isAfter(start)
                || ChronoUnit.DAYS.between(semester.getStartDate(), semester.getEndDate()) > 741)
            throw new AppException(RecurringBookingError.INVALID_RECURRING_PATTERN);
        if (Boolean.TRUE.equals(
                jdbc.queryForObject(
                        "RecurringBookingService.create.2",
                        Boolean.class,
                        actor.getId(),
                        lecturer.getId(),
                        semester.getId(),
                        request.getDayOfWeek(),
                        request.getStartTime(),
                        request.getEndTime())))
            throw new AppException(RecurringBookingError.RECURRING_PATTERN_EXISTS);
        Instant now = clock.instant();
        LocalDate first = now.atZone(institutionZone).toLocalDate();
        if (first.isBefore(semester.getStartDate())) first = semester.getStartDate();
        List<Slot> candidates = new ArrayList<>();
        // CẦN GIỮ: giữ toàn bộ slot locks theo thứ tự trước tạo occurrence/publish. Lecturer lock
        // chặn regenerate.
        for (Slot slot : slots.findFutureForUpdate(lecturer.getId(), now))
            if (!slot.getStartAt()
                            .isBefore(
                                    semester.getStartDate()
                                            .atStartOfDay(institutionZone)
                                            .toInstant())
                    && slot.getEndAt()
                            .isBefore(
                                    semester.getEndDate()
                                            .plusDays(1)
                                            .atStartOfDay(institutionZone)
                                            .toInstant()
                                            .plusNanos(1))) candidates.add(slot);
        Map<Instant, Slot> byStart = new HashMap<>();
        for (Slot slot : candidates) byStart.put(slot.getStartAt(), slot);
        Instant from = first.atStartOfDay(institutionZone).toInstant(),
                to = semester.getEndDate().plusDays(1).atStartOfDay(institutionZone).toInstant();
        ConflictService.Context context =
                conflicts.prepare(candidates, actor, semester, from, to, now);
        List<Slot> selected = new ArrayList<>();
        List<RecurringSkipResponse> skipped = new ArrayList<>();
        for (LocalDate date =
                        first.with(
                                TemporalAdjusters.nextOrSame(DayOfWeek.of(request.getDayOfWeek())));
                !date.isAfter(semester.getEndDate());
                date = date.plusWeeks(1)) {
            Instant expected = date.atTime(start).atZone(institutionZone).toInstant(),
                    expectedEnd = date.atTime(end).atZone(institutionZone).toInstant();
            if (!expected.isAfter(now)) continue;
            Slot slot = byStart.get(expected);
            if (slot == null || !slot.getEndAt().equals(expectedEnd)) {
                skipped.add(new RecurringSkipResponse(date, "NO_MATCHING_SLOT"));
                continue;
            }
            ConflictService.Assessment assessment = conflicts.assess(slot, context);
            if (!assessment.isAvailable()) {
                skipped.add(new RecurringSkipResponse(date, "LECTURER_UNAVAILABLE"));
                continue;
            }
            if (assessment.isConflict())
                throw new AppException(ScheduleEntryError.SCHEDULE_CONFLICT);
            selected.add(slot);
        }
        if (selected.isEmpty())
            throw new AppException(RecurringBookingError.RECURRING_NO_OCCURRENCES);
        RecurringBooking parent =
                series.saveAndFlush(
                        RecurringBooking.builder()
                                .student(actor)
                                .lecturer(lecturer)
                                .semester(semester)
                                .dayOfWeek(request.getDayOfWeek())
                                .startTime(start)
                                .endTime(end)
                                .createdAt(now)
                                .skippedDates(mapper.writeValueAsString(skipped))
                                .build());
        bookingService.createRecurringOccurrences(parent, actor, selected);
        RecurringSeriesResponse response = response(parent, occurrences(List.of(parent.getId())));
        if (key != null)
            jdbc.update(
                    "RecurringBookingService.create.3",
                    actor.getId(),
                    key,
                    hash,
                    mapper.writeValueAsString(response),
                    now);
        return response;
    }

    @UnitOfWork(readOnly = true)
    public List<RecurringSeriesResponse> mine(AccessIdentity jwt) {
        User actor = readActor(jwt);
        if (actor.getRole() != UserRole.STUDENT) throw new AppException(AuthError.ACCESS_DENIED);
        List<RecurringBooking> parents =
                series.findTop201ByStudentIdOrderByCreatedAtDescIdAsc(actor.getId());
        if (parents.size() > 200)
            throw new AppException(RecurringBookingError.RECURRING_LIMIT_EXCEEDED);
        List<UUID> ids = new ArrayList<>();
        for (RecurringBooking parent : parents) ids.add(parent.getId());
        Map<UUID, List<RecurringOccurrenceResponse>> occurrences = occurrences(ids);
        List<RecurringSeriesResponse> result = new ArrayList<>();
        for (RecurringBooking parent : parents) result.add(response(parent, occurrences));
        return result;
    }

    @UnitOfWork(readOnly = true)
    public RecurringSeriesResponse detail(AccessIdentity jwt, UUID id) {
        User actor = readActor(jwt);
        RecurringBooking parent =
                series.findDetailById(id)
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                RecurringBookingError.RECURRING_SERIES_NOT_FOUND));
        requireViewer(actor, parent);
        return response(parent, occurrences(List.of(id)));
    }

    @UnitOfWork
    public void cancel(AccessIdentity jwt, UUID id, String reason) {
        List<Map<String, Object>> identity =
                jdbc.queryForList("RecurringBookingService.cancel.1", id);
        if (identity.isEmpty())
            throw new AppException(RecurringBookingError.RECURRING_SERIES_NOT_FOUND);
        UUID studentId = (UUID) identity.get(0).get("student_id"),
                lecturerId = (UUID) identity.get(0).get("lecturer_id");
        List<UUID> affected = new ArrayList<>(List.of(actorId(jwt), studentId, lecturerId));
        affected.addAll(
                jdbc.query(
                        "RecurringBookingService.cancel.2",
                        (row, index) -> row.getObject(1, UUID.class),
                        id,
                        clock.instant()));
        Map<UUID, User> locked = lockUsers(jwt, affected);
        User actor = locked.get(actorId(jwt));
        semesters.lockForScheduling();
        RecurringBooking parent =
                series.findDetailById(id)
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                RecurringBookingError.RECURRING_SERIES_NOT_FOUND));
        requireViewer(actor, parent);
        if (parent.isCancelled()) return;
        List<UUID> slotIds =
                jdbc.query(
                        "RecurringBookingService.cancel.3",
                        (row, index) -> row.getObject(1, UUID.class),
                        id,
                        clock.instant());
        for (UUID slotId : slotIds) slots.findLockedById(slotId).orElseThrow();
        List<UUID> ids =
                jdbc.query(
                        "RecurringBookingService.cancel.4",
                        (row, index) -> row.getObject(1, UUID.class),
                        id,
                        clock.instant());
        List<Booking> rows = new ArrayList<>();
        for (UUID bookingId : ids) {
            for (UUID member :
                    jdbc.query(
                            "RecurringBookingService.cancel.5",
                            (row, index) -> row.getObject(1, UUID.class),
                            bookingId))
                if (!locked.containsKey(member))
                    throw new AppException(WaitlistEntryError.WAITLIST_CHANGED);
            rows.add(bookings.findById(bookingId).orElseThrow());
        }
        parent.setCancelled(true);
        series.saveAndFlush(parent);
        bookingService.cancelRecurringOccurrences(
                actor, rows, reason == null ? null : reason.strip());
    }

    private Map<UUID, List<RecurringOccurrenceResponse>> occurrences(List<UUID> ids) {
        Map<UUID, List<RecurringOccurrenceResponse>> result = new HashMap<>();
        if (ids.isEmpty()) return result;
        jdbc.named()
                .query(
                        "RecurringBookingService.occurrences.1",
                        Map.of("ids", ids),
                        (DataAccess.Consumer)
                                row ->
                                        result.computeIfAbsent(
                                                        row.getObject(
                                                                "recurring_booking_id", UUID.class),
                                                        ignored -> new ArrayList<>())
                                                .add(
                                                        new RecurringOccurrenceResponse(
                                                                row.getObject("id", UUID.class),
                                                                row.getInstant("start_at"),
                                                                row.getInstant("end_at"),
                                                                BookingStatus.valueOf(
                                                                        row.getString("status")))));
        return result;
    }

    private RecurringSeriesResponse response(
            RecurringBooking parent, Map<UUID, List<RecurringOccurrenceResponse>> occurrences) {
        List<RecurringSkipResponse> skipped = new ArrayList<>();
        for (JsonNode row : mapper.readTree(parent.getSkippedDates()))
            skipped.add(mapper.treeToValue(row, RecurringSkipResponse.class));
        String status =
                parent.isCancelled()
                        ? "CANCELLED"
                        : parent.getSemester()
                                        .getEndDate()
                                        .isBefore(
                                                clock.instant()
                                                        .atZone(institutionZone)
                                                        .toLocalDate())
                                ? "ENDED"
                                : "ACTIVE";
        return new RecurringSeriesResponse(
                parent.getId(),
                parent.getStudent().getId(),
                parent.getLecturer().getId(),
                parent.getLecturer().getFullName(),
                parent.getLecturer().getDepartment(),
                parent.getSemester().getId(),
                parent.getSemester().getName(),
                parent.getDayOfWeek(),
                parent.getStartTime().format(DateTimeFormatter.ofPattern("HH:mm")),
                parent.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm")),
                status,
                parent.getCreatedAt(),
                occurrences.getOrDefault(parent.getId(), List.of()),
                skipped);
    }

    private Map<UUID, User> lockUsers(AccessIdentity jwt, List<UUID> ids) {
        if ("ADMIN".equals(jwt.getClaimAsString("role")))
            jdbc.execute("RecurringBookingService.lockUsers.1");
        List<UUID> sorted = new ArrayList<>(new HashSet<>(ids));
        sorted.sort(Comparator.comparing(UUID::toString));
        Map<UUID, User> result = new HashMap<>();
        for (UUID id : sorted) {
            if (jdbc.query(
                            "RecurringBookingService.lockUsers.2",
                            (row, index) -> row.getObject(1, UUID.class),
                            id)
                    .isEmpty()) throw new AppException(UserError.USER_NOT_FOUND);
            result.put(id, users.findById(id).orElseThrow());
        }
        if (!AccountIdentity.matches(result.get(actorId(jwt)), jwt))
            throw new AppException(AuthError.UNAUTHENTICATED);
        return result;
    }

    private User readActor(AccessIdentity jwt) {
        User actor =
                users.findById(actorId(jwt))
                        .orElseThrow(() -> new AppException(AuthError.UNAUTHENTICATED));
        if (!AccountIdentity.matches(actor, jwt)) throw new AppException(AuthError.UNAUTHENTICATED);
        return actor;
    }

    private UUID actorId(AccessIdentity jwt) {
        return UUID.fromString(jwt.getSubject());
    }

    private void requireViewer(User actor, RecurringBooking parent) {
        if (actor.getRole() != UserRole.ADMIN && !actor.getId().equals(parent.getStudent().getId()))
            throw new AppException(RecurringBookingError.RECURRING_SERIES_NOT_FOUND);
    }

    private void validateKey(String key) {
        if (key != null && !key.matches("[\\x21-\\x7E]{1,128}"))
            throw new AppException(BookingError.INVALID_IDEMPOTENCY_KEY);
    }

    private String hash(Object request) {
        try {
            return HexFormat.of()
                    .formatHex(
                            MessageDigest.getInstance("SHA-256")
                                    .digest(
                                            mapper.writeValueAsString(request)
                                                    .getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
