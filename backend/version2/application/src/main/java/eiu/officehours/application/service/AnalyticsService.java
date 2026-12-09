package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.AnalyticsQuery;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.*;

import java.time.*;
import java.time.temporal.*;
import java.util.*;

@RequiredArgsConstructor
@UnitOfWork(readOnly = true, isolation = UnitOfWork.Isolation.REPEATABLE_READ)
public class AnalyticsService {
    private final DataAccess jdbc;
    private final UserRepository users;
    private final SemesterRepository terms;
    private final SemesterService semesters;
    private final ResearchMetricsService metrics;
    private final Clock clock;
    private final ZoneId institutionZone;

    private Map<String, Object> period(AnalyticsQuery query) {
        LocalDate from = query.getFrom(), to = query.getTo();
        if ((from == null) != (to == null))
            throw new AppException(AnalyticsError.INVALID_REPORT_RANGE);
        Semester semester =
                query.getSemesterId() == null
                        ? terms.findByIsActiveTrue().orElse(null)
                        : semesters.resolveSemester(query.getSemesterId());
        if (from == null) {
            to =
                    semester == null
                            ? clock.instant().atZone(institutionZone).toLocalDate()
                            : semester.getEndDate();
            from = semester == null ? to.minusDays(29) : semester.getStartDate();
        }
        if (to.equals(LocalDate.MAX)
                || to.isBefore(from)
                || ChronoUnit.DAYS.between(from, to) >= 366)
            throw new AppException(AnalyticsError.INVALID_REPORT_RANGE);
        Map<String, Object> result = new HashMap<>();
        result.put("from", from.atStartOfDay(institutionZone).toInstant());
        result.put("to", to.plusDays(1).atStartOfDay(institutionZone).toInstant());
        result.put(
                "department", query.getDepartment() == null ? "" : query.getDepartment().strip());
        result.put("includeOverrides", query.isIncludeOverrides());
        return result;
    }

    private DataAccess named() {
        return jdbc.named();
    }

    public List<AdvisorLoadResponse> advisorLoad(AnalyticsQuery query) {
        Map<String, Object> params = period(query);
        List<AdvisorLoadResponse> result =
                named().query(
                                "AnalyticsService.advisorLoad.1",
                                params,
                                (row, index) ->
                                        new AdvisorLoadResponse(
                                                row.getObject("id", UUID.class),
                                                row.getString("full_name"),
                                                row.getString("department"),
                                                row.getInt("bookings"),
                                                row.getInt("pending"),
                                                row.getInt("confirmed"),
                                                row.getInt("completed"),
                                                row.getInt("no_show"),
                                                row.getDouble("hours"),
                                                row.getInt("accesses")));
        if (result.size() > 1000) throw new AppException(AnalyticsError.REPORT_LIMIT_EXCEEDED);
        return result;
    }

    public NoShowReportResponse noShow(AnalyticsQuery query) {
        List<AdvisorLoadResponse> rows = advisorLoad(query);
        int completed = 0, noShow = 0;
        List<NoShowGroupResponse> lecturers = new ArrayList<>();
        Map<String, int[]> departments = new TreeMap<>();
        for (AdvisorLoadResponse row : rows) {
            completed += row.getCompleted();
            noShow += row.getNoShow();
            lecturers.add(
                    new NoShowGroupResponse(
                            row.getLecturerId().toString(),
                            row.getLecturerName(),
                            row.getCompleted(),
                            row.getNoShow(),
                            metrics.percent(
                                    row.getNoShow(), row.getCompleted() + row.getNoShow())));
            int[] department =
                    departments.computeIfAbsent(
                            Objects.toString(row.getDepartment(), "Unassigned"),
                            ignored -> new int[2]);
            department[0] += row.getCompleted();
            department[1] += row.getNoShow();
        }
        List<NoShowGroupResponse> grouped = new ArrayList<>();
        for (Map.Entry<String, int[]> entry : departments.entrySet())
            grouped.add(
                    new NoShowGroupResponse(
                            entry.getKey(),
                            entry.getKey(),
                            entry.getValue()[0],
                            entry.getValue()[1],
                            metrics.percent(
                                    entry.getValue()[1],
                                    entry.getValue()[0] + entry.getValue()[1])));
        return new NoShowReportResponse(
                completed, noShow, metrics.percent(noShow, completed + noShow), lecturers, grouped);
    }

    private List<UUID> population(Map<String, Object> params) {
        List<UUID> ids =
                named().query(
                                "AnalyticsService.population.1",
                                params,
                                (row, index) -> row.getObject(1, UUID.class));
        if (ids.size() > 10000) throw new AppException(AnalyticsError.REPORT_LIMIT_EXCEEDED);
        return ids;
    }

    public EquityReportResponse equity(AnalyticsQuery query) {
        Map<String, Object> params = period(query);
        List<UUID> students = population(params);
        Map<UUID, Integer> indexes = new HashMap<>();
        for (int i = 0; i < students.size(); i++) indexes.put(students.get(i), i);
        double[] wins = new double[students.size()], lecturerAccess = new double[students.size()];
        Map<UUID, Set<UUID>> access = new HashMap<>();
        named().query(
                        "AnalyticsService.equity.1",
                        params,
                        (DataAccess.Consumer)
                                row -> {
                                    UUID student = row.getObject("student_id", UUID.class);
                                    Integer index = indexes.get(student);
                                    if (index != null) {
                                        wins[index]++;
                                        access.computeIfAbsent(student, ignored -> new HashSet<>())
                                                .add(row.getObject("lecturer_id", UUID.class));
                                    }
                                });
        int total = 0, withAccess = 0;
        for (int i = 0; i < students.size(); i++) {
            lecturerAccess[i] = access.getOrDefault(students.get(i), Set.of()).size();
            total += (int) wins[i];
            if (wins[i] > 0) withAccess++;
        }
        return new EquityReportResponse(
                students.size(),
                total,
                metrics.gini(wins),
                metrics.gini(lecturerAccess),
                metrics.percent(withAccess, students.size()),
                metrics.positiveRatio(wins),
                query.isIncludeOverrides(),
                metrics.lorenz(wins));
    }

    @Getter
    @RequiredArgsConstructor
    private static class Observation {
        final String policy;
        final boolean active;
        int runs, offers, accepted, rejected, pending;
        final Set<UUID> slots = new HashSet<>(), filled = new HashSet<>();
        final Map<UUID, Integer> wins = new HashMap<>();
        final Map<UUID, Set<UUID>> lecturers = new HashMap<>();
        final List<Double> waits = new ArrayList<>();
    }

    public List<PolicyComparisonResponse> comparison(AnalyticsQuery query) {
        Map<String, Object> params = period(query);
        List<UUID> students = population(params);
        Map<String, Observation> observed = new TreeMap<>();
        jdbc.query(
                "AnalyticsService.comparison.1",
                (DataAccess.Consumer)
                        row ->
                                observed.put(
                                        row.getString("name"),
                                        new Observation(
                                                row.getString("name"),
                                                row.getBoolean("is_active"))));
        Map<UUID, Observation> bookingPolicies = new HashMap<>();
        Map<UUID, UUID> bookingOwners = new HashMap<>();
        named().query(
                        "AnalyticsService.comparison.2",
                        params,
                        (DataAccess.Consumer)
                                row -> {
                                    Observation value = observed.get(row.getString("policy_name"));
                                    if (value == null) return;
                                    value.runs++;
                                    value.slots.add(row.getObject("slot_id", UUID.class));
                                    if (row.getObject("winner_entry_id") == null) return;
                                    value.offers++;
                                    String action = row.getString("action");
                                    if ("ACCEPTED".equals(action)) {
                                        value.accepted++;
                                        String requested = row.getString("requested_at");
                                        if (requested != null)
                                            value.waits.add(
                                                    Math.max(
                                                            0,
                                                            Duration.between(
                                                                                    Instant.parse(
                                                                                            requested),
                                                                                    row.getInstant(
                                                                                            "occurred_at"))
                                                                            .toMillis()
                                                                    / 60000d));
                                        if (Set.of("CONFIRMED", "COMPLETED", "NO_SHOW")
                                                .contains(
                                                        Objects.toString(
                                                                row.getString("booking_status"),
                                                                ""))) {
                                            value.filled.add(row.getObject("slot_id", UUID.class));
                                            UUID student = row.getObject("student_id", UUID.class);
                                            value.wins.merge(student, 1, Integer::sum);
                                            value.lecturers
                                                    .computeIfAbsent(
                                                            student, ignored -> new HashSet<>())
                                                    .add(row.getObject("lecturer_id", UUID.class));
                                            bookingPolicies.put(
                                                    row.getObject("booking_id", UUID.class), value);
                                            bookingOwners.put(
                                                    row.getObject("booking_id", UUID.class),
                                                    student);
                                        }
                                    } else if (action != null) value.rejected++;
                                    else value.pending++;
                                });
        if (!bookingPolicies.isEmpty())
            named().query(
                            "AnalyticsService.comparison.3",
                            Map.of("ids", bookingPolicies.keySet()),
                            (DataAccess.Consumer)
                                    row -> {
                                        UUID booking = row.getObject("booking_id", UUID.class),
                                                student = row.getObject("student_id", UUID.class);
                                        if (student.equals(bookingOwners.get(booking))) return;
                                        Observation value = bookingPolicies.get(booking);
                                        value.wins.merge(student, 1, Integer::sum);
                                        value.lecturers
                                                .computeIfAbsent(
                                                        student, ignored -> new HashSet<>())
                                                .add(row.getObject("lecturer_id", UUID.class));
                                    });
        List<PolicyComparisonResponse> result = new ArrayList<>();
        for (Observation row : observed.values()) {
            double[] wins = new double[students.size()], access = new double[students.size()];
            for (int i = 0; i < students.size(); i++) {
                wins[i] = row.wins.getOrDefault(students.get(i), 0);
                access[i] = row.lecturers.getOrDefault(students.get(i), Set.of()).size();
            }
            result.add(
                    new PolicyComparisonResponse(
                            row.policy,
                            row.active,
                            row.runs,
                            row.slots.size(),
                            row.offers,
                            row.accepted,
                            row.rejected,
                            row.pending,
                            row.filled.size(),
                            metrics.gini(wins),
                            metrics.gini(access),
                            row.slots.isEmpty()
                                    ? null
                                    : metrics.percent(row.filled.size(), row.slots.size()),
                            row.waits.isEmpty() ? null : metrics.mean(row.waits)));
        }
        return result;
    }

    public DashboardSummaryResponse dashboard(AccessIdentity jwt) {
        User actor =
                users.findById(UUID.fromString(jwt.getSubject()))
                        .orElseThrow(() -> new AppException(AuthError.UNAUTHENTICATED));
        if (!AccountIdentity.matches(actor, jwt)) throw new AppException(AuthError.UNAUTHENTICATED);
        LocalDate
                first =
                        clock.instant()
                                .atZone(institutionZone)
                                .toLocalDate()
                                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),
                last = first.plusDays(6);
        Map<String, Object> params = new HashMap<>();
        params.put("from", first.atStartOfDay(institutionZone).toInstant());
        params.put("to", last.plusDays(1).atStartOfDay(institutionZone).toInstant());
        params.put("actor", actor.getId());
        params.put("role", actor.getRole().name());
        params.put("now", clock.instant());

        Map<String, Object> counts = named().queryForMap("AnalyticsService.dashboard.1", params);
        int activeUsers =
                actor.getRole() == UserRole.ADMIN
                        ? jdbc.queryForObject("AnalyticsService.dashboard.2", Integer.class)
                        : 0;
        int waiting = named().queryForObject("AnalyticsService.dashboard.3", params, Integer.class);
        int unread =
                jdbc.queryForObject("AnalyticsService.dashboard.4", Integer.class, actor.getId());
        double utilization = 0;
        if (actor.getRole() != UserRole.STUDENT) {
            Map<String, Object> slots = named().queryForMap("AnalyticsService.dashboard.5", params);
            utilization =
                    metrics.percent(
                            ((Number) slots.get("filled")).longValue(),
                            ((Number) slots.get("total")).longValue());
        }
        return new DashboardSummaryResponse(
                first,
                last,
                activeUsers,
                ((Number) counts.get("total")).intValue(),
                ((Number) counts.get("pending")).intValue(),
                ((Number) counts.get("confirmed")).intValue(),
                ((Number) counts.get("completed")).intValue(),
                waiting,
                unread,
                utilization);
    }
}
