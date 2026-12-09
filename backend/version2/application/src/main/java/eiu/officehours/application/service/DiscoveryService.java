package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.DiscoveryQuery;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.*;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.*;
import java.util.*;

@RequiredArgsConstructor
@UnitOfWork(readOnly = true)
public class DiscoveryService {
    private final UserRepository users;
    private final LecturerProfileRepository profiles;
    private final SlotRepository slots;
    private final SemesterRepository semesters;
    private final SemesterService semesterService;
    private final WaitlistEntryRepository waitlists;
    private final ConflictService conflicts;
    private final Clock clock;
    private final ZoneId institutionZone;
    private static final int CANDIDATE_LIMIT = 20000;

    @Getter
    @AllArgsConstructor
    private static class Period {
        private Semester semester;
        private Instant from;
        private Instant to;
        private Instant now;
    }

    public PageResponse<LecturerResponse> lecturers(AccessIdentity jwt, DiscoveryQuery query) {
        User requester = requester(jwt);
        boolean filter = query.isAvailableOnly() || query.getDayOfWeek() != null;
        List<UUID> ids = new ArrayList<>();
        if (filter) {
            Period period = period(query, semesterService.resolveSemester(query.getSemesterId()));
            DiscoveryQuery scope = new DiscoveryQuery();
            scope.setQ(query.getQ());
            scope.setDepartment(query.getDepartment());
            scope.setDayOfWeek(query.getDayOfWeek());
            for (Slot slot : eligible(scope, period, requester))
                if (!ids.contains(slot.getLecturer().getId())) ids.add(slot.getLecturer().getId());
            if (ids.isEmpty()) return page(List.of(), query);
        } else ids.add(new UUID(0, 0));
        Page<User> result =
                users.searchLecturers(
                        UserRole.LECTURER,
                        keyword(query.getQ()),
                        text(query.getDepartment()),
                        filter,
                        ids,
                        PageRequest.of(
                                query.getPage(), query.getSize(), sort(query.getSort(), true)));
        Map<UUID, LecturerProfile> profileMap = profileMap(result.getContent());
        List<LecturerResponse> responses = new ArrayList<>();
        for (User user : result)
            responses.add(lecturerResponse(user, profileMap.get(user.getId())));
        return new PageResponse<>(
                responses,
                result.getTotalElements(),
                result.getTotalPages(),
                result.getNumber(),
                result.getSize());
    }

    public LecturerResponse lecturer(UUID id) {
        return lecturerResponse(requireLecturer(id), profiles.findById(id).orElse(null));
    }

    public List<BookableSlotResponse> lecturerSlots(
            AccessIdentity jwt, UUID id, DiscoveryQuery query) {
        requireLecturer(id);
        query.setLecturerId(id);
        Period period = period(query, semesterService.resolveSemester(query.getSemesterId()));
        List<BookableSlotResponse> responses = new ArrayList<>();
        User user = requester(jwt);
        boolean includeWaitlist = query.isIncludeWaitlist() && user.getRole() == UserRole.STUDENT;
        List<Slot> candidates = candidates(query, period, includeWaitlist);
        ConflictService.Context context =
                conflicts.prepare(
                        candidates, user, period.semester, period.from, period.to, period.now);
        for (Slot slot : candidates) {
            ConflictService.Assessment assessment = conflicts.assess(slot, context);
            boolean queue = includeWaitlist && conflicts.canJoinWaitlist(slot, context);
            if (assessment.isRequestable() || queue)
                responses.add(
                        new BookableSlotResponse(
                                slot.getId(),
                                id,
                                slot.getStartAt(),
                                slot.getEndAt(),
                                assessment.isAvailable(),
                                assessment.isConflict(),
                                queue));
        }
        return responses;
    }

    public SlotDetailResponse detail(AccessIdentity jwt, UUID id) {
        User requester = requester(jwt);
        Slot slot =
                slots.findDetailById(id)
                        .orElseThrow(() -> new AppException(SlotError.SLOT_NOT_FOUND));
        requireLecturer(slot.getLecturer().getId());
        Semester semester = slot.getRule() == null ? null : slot.getRule().getSemester();
        if (semester == null) {
            LocalDate start = slot.getStartAt().atZone(institutionZone).toLocalDate();
            LocalDate end = slot.getEndAt().minusNanos(1).atZone(institutionZone).toLocalDate();
            List<Semester> matches =
                    semesters
                            .findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByIsActiveDescStartDateDescIdAsc(
                                    start, end);
            if (!matches.isEmpty()) semester = matches.get(0);
        }
        Instant now = clock.instant();
        ConflictService.Context context =
                conflicts.prepare(
                        List.of(slot),
                        requester,
                        semester,
                        slot.getStartAt(),
                        slot.getEndAt(),
                        now);
        ConflictService.Assessment assessment = conflicts.assess(slot, context);
        return new SlotDetailResponse(
                slot.getId(),
                slot.getLecturer().getId(),
                slot.getStartAt(),
                slot.getEndAt(),
                assessment.isAvailable(),
                assessment.isConflict(),
                slot.getStatus(),
                slot.getCapacity(),
                queueCounts(List.of(slot), now).getOrDefault(slot.getId(), 0L),
                requester.getRole() == UserRole.STUDENT
                        && conflicts.canJoinWaitlist(slot, context));
    }

    public PageResponse<AdminSlotResponse> adminSlots(AccessIdentity jwt, DiscoveryQuery query) {
        requester(jwt);
        Period period = period(query, semesterService.resolveSemester(query.getSemesterId()));
        List<Slot> candidates = candidates(query, period, !query.isAvailableOnly());
        ConflictService.Context context =
                conflicts.prepare(
                        candidates, null, period.semester, period.from, period.to, period.now);
        List<Slot> filtered = new ArrayList<>();
        for (Slot slot : candidates)
            if (!query.isAvailableOnly() || conflicts.assess(slot, context).isRequestable())
                filtered.add(slot);
        PageResponse<Slot> selected = page(filtered, query);
        Map<UUID, Long> counts = queueCounts(selected.getContent(), period.now);
        List<AdminSlotResponse> result = new ArrayList<>();
        for (Slot slot : selected.getContent()) {
            ConflictService.Assessment assessment = conflicts.assess(slot, context);
            result.add(
                    new AdminSlotResponse(
                            slot.getId(),
                            slot.getLecturer().getId(),
                            slot.getStartAt(),
                            slot.getEndAt(),
                            assessment.isAvailable(),
                            false,
                            slot.getLecturer().getFullName(),
                            slot.getLecturer().getDepartment(),
                            slot.getStatus(),
                            slot.getCapacity(),
                            slot.isPublished(),
                            counts.getOrDefault(slot.getId(), 0L)));
        }
        return new PageResponse<>(
                result,
                selected.getTotalElements(),
                selected.getTotalPages(),
                selected.getPage(),
                selected.getSize());
    }

    public PageResponse<SuggestedSlotResponse> suggestions(
            AccessIdentity jwt, DiscoveryQuery query) {
        if (query.getSize() > 20) throw new AppException(SlotError.INVALID_SLOT_QUERY);
        User user = requester(jwt);
        requireStudent(user);
        Semester semester = semesters.findByIsActiveTrue().orElse(null);
        if (semester == null) return page(List.of(), query);
        Instant now = clock.instant();
        Instant end =
                query.getCategory() == SuggestionCategory.SOON
                        ? now.plus(Duration.ofHours(48))
                        : now.atZone(institutionZone)
                                .toLocalDate()
                                .plusDays(14)
                                .atStartOfDay(institutionZone)
                                .toInstant();
        Period period = bounded(semester, now, end, now);
        List<Slot> filtered = new ArrayList<>();
        for (Slot slot : eligible(query, period, user)) {
            String department =
                    Objects.toString(slot.getLecturer().getDepartment(), "")
                            .toLowerCase(Locale.ROOT);
            if (query.getCategory() == SuggestionCategory.CS && !department.contains("computer"))
                continue;
            if (query.getCategory() == SuggestionCategory.MATH
                    && !department.contains("math")
                    && !department.contains("physic")
                    && !department.contains("econ")) continue;
            filtered.add(slot);
        }
        PageResponse<Slot> selected = page(filtered, query);
        List<User> lecturers = new ArrayList<>();
        for (Slot slot : selected.getContent()) lecturers.add(slot.getLecturer());
        Map<UUID, LecturerProfile> profileMap = profileMap(lecturers);
        List<SuggestedSlotResponse> result = new ArrayList<>();
        LocalDate today = now.atZone(institutionZone).toLocalDate();
        for (Slot slot : selected.getContent()) {
            User lecturer = slot.getLecturer();
            LecturerProfile profile = profileMap.get(lecturer.getId());
            ZonedDateTime start = slot.getStartAt().atZone(institutionZone);
            LocalDate date = start.toLocalDate();
            String label =
                    date.equals(today)
                            ? "Today"
                            : date.equals(today.plusDays(1))
                                    ? "Tomorrow"
                                    : start.format(
                                            DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH));
            result.add(
                    new SuggestedSlotResponse(
                            slot.getId(),
                            lecturer.getId(),
                            lecturer.getFullName(),
                            lecturer.getDepartment(),
                            profile == null ? null : profile.getPhotoUrl(),
                            slot.getStartAt(),
                            slot.getEndAt(),
                            start.getDayOfWeek().getValue(),
                            label,
                            start.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)),
                            profile == null ? lecturer.getDepartment() : profile.getSpecialty(),
                            profile == null ? null : profile.getBlurb(),
                            true));
        }
        return new PageResponse<>(
                result,
                selected.getTotalElements(),
                selected.getTotalPages(),
                selected.getPage(),
                selected.getSize());
    }

    public List<TodayAvailabilityResponse> today(AccessIdentity jwt, DiscoveryQuery query) {
        User user = requester(jwt);
        requireStudent(user);
        Semester semester = semesters.findByIsActiveTrue().orElse(null);
        if (semester == null) return List.of();
        Instant now = clock.instant();
        LocalDate date = now.atZone(institutionZone).toLocalDate();
        Period period =
                bounded(
                        semester,
                        date.atStartOfDay(institutionZone).toInstant(),
                        date.plusDays(1).atStartOfDay(institutionZone).toInstant(),
                        now);
        List<TodayAvailabilityResponse> result = new ArrayList<>();
        for (Slot slot : eligible(query, period, user)) {
            if (result.size() >= query.getSize()) break;
            result.add(
                    new TodayAvailabilityResponse(
                            slot.getLecturer().getId(),
                            slot.getLecturer().getFullName(),
                            slot.getLecturer().getDepartment(),
                            slot.getStartAt(),
                            slot.getEndAt()));
        }
        return result;
    }

    public PageResponse<PublicSlotResponse> publicSlots(DiscoveryQuery query) {
        Semester semester = semesters.findByIsActiveTrue().orElse(null);
        if (semester == null) return page(List.of(), query);
        // Public luôn là tuần hiện tại; không nhận khoảng thời gian tùy ý để quét lịch.
        DiscoveryQuery scope = new DiscoveryQuery();
        scope.setPage(query.getPage());
        scope.setSize(query.getSize());
        scope.setDepartment(query.getDepartment());
        List<PublicSlotResponse> result = new ArrayList<>();
        for (Slot slot : eligible(scope, period(scope, semester), null))
            result.add(
                    new PublicSlotResponse(
                            slot.getLecturer().getFullName(),
                            slot.getLecturer().getDepartment(),
                            slot.getStartAt(),
                            slot.getEndAt()));
        return page(result, scope);
    }

    private List<Slot> eligible(DiscoveryQuery query, Period period, User user) {
        List<Slot> candidates = candidates(query, period, false);
        ConflictService.Context context =
                conflicts.prepare(
                        candidates, user, period.semester, period.from, period.to, period.now);
        List<Slot> result = new ArrayList<>();
        for (Slot slot : candidates)
            if (conflicts.assess(slot, context).isRequestable()) result.add(slot);
        return result;
    }

    private List<Slot> candidates(DiscoveryQuery query, Period period, boolean includeUnavailable) {
        if (!period.from.isBefore(period.to)) return List.of();
        Slice<Slot> result =
                slots.findDiscoveryCandidates(
                        UserRole.LECTURER,
                        period.from,
                        period.to,
                        period.semester.getId(),
                        query.getLecturerId(),
                        text(query.getDepartment()),
                        keyword(query.getQ()),
                        query.getStatus() == null ? null : query.getStatus().name(),
                        includeUnavailable,
                        SlotStatus.OPEN,
                        period.now,
                        PageRequest.of(0, CANDIDATE_LIMIT, sort(query.getSort(), false)));
        // CẦN GIỮ: không cắt trước conflict/pagination vì sẽ trả sai tổng và bỏ sót slot hợp lệ.
        if (result.hasNext()) throw new AppException(SlotError.DISCOVERY_LIMIT_EXCEEDED);
        if (query.getDayOfWeek() == null) return result.getContent();
        List<Slot> filtered = new ArrayList<>();
        for (Slot slot : result)
            if (slot.getStartAt().atZone(institutionZone).getDayOfWeek().getValue()
                    == query.getDayOfWeek()) filtered.add(slot);
        return filtered;
    }

    private Period period(DiscoveryQuery query, Semester semester) {
        Instant now = clock.instant();
        LocalDate start, end;
        try {
            if (query.getWeek() != null && (query.getFrom() != null || query.getTo() != null))
                throw new IllegalArgumentException();
            if (query.getFrom() != null || query.getTo() != null) {
                start = Objects.requireNonNull(query.getFrom());
                end = Objects.requireNonNull(query.getTo());
                if (end.isBefore(start) || ChronoUnit.DAYS.between(start, end) >= 31)
                    throw new IllegalArgumentException();
            } else {
                start =
                        now.atZone(institutionZone)
                                .toLocalDate()
                                .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                if (query.getWeek() != null) {
                    if (!query.getWeek().matches("[0-9]{4}-W[0-9]{2}"))
                        throw new IllegalArgumentException();
                    int year = Integer.parseInt(query.getWeek().substring(0, 4)),
                            week = Integer.parseInt(query.getWeek().substring(6));
                    start =
                            LocalDate.of(year, 1, 4)
                                    .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                                    .plusWeeks(week - 1);
                    if (start.get(IsoFields.WEEK_BASED_YEAR) != year
                            || start.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR) != week)
                        throw new IllegalArgumentException();
                }
                end = start.plusDays(6);
            }
            return bounded(
                    semester,
                    start.atStartOfDay(institutionZone).toInstant(),
                    end.plusDays(1).atStartOfDay(institutionZone).toInstant(),
                    now);
        } catch (DateTimeException | IllegalArgumentException | NullPointerException exception) {
            throw new AppException(SlotError.INVALID_SLOT_QUERY);
        }
    }

    private Period bounded(Semester semester, Instant from, Instant to, Instant now) {
        Instant first = semester.getStartDate().atStartOfDay(institutionZone).toInstant();
        Instant last = semester.getEndDate().plusDays(1).atStartOfDay(institutionZone).toInstant();
        return new Period(
                semester, from.isBefore(first) ? first : from, to.isAfter(last) ? last : to, now);
    }

    private Sort sort(String value, boolean directory) {
        String[] parts =
                value == null
                        ? new String[] {directory ? "name" : "startAt", "asc"}
                        : value.split(",", -1);
        Set<String> allowed =
                directory ? Set.of("name", "department", "id") : Set.of("startAt", "endAt", "id");
        if (parts.length > 2
                || !allowed.contains(parts[0])
                || (parts.length == 2 && !Set.of("asc", "desc").contains(parts[1])))
            throw new AppException(SlotError.INVALID_SLOT_QUERY);
        String field = parts[0].equals("name") ? "fullName" : parts[0];
        Sort order =
                Sort.by(
                        parts.length == 2 && parts[1].equals("desc")
                                ? Sort.Direction.DESC
                                : Sort.Direction.ASC,
                        field);
        return field.equals("id") ? order : order.and(Sort.by("id"));
    }

    private <T> PageResponse<T> page(List<T> values, DiscoveryQuery query) {
        long offset = (long) query.getPage() * query.getSize();
        List<T> selected =
                offset >= values.size()
                        ? List.of()
                        : values.subList(
                                (int) offset,
                                (int) Math.min(values.size(), offset + query.getSize()));
        return new PageResponse<>(
                selected,
                values.size(),
                (int) ((values.size() + (long) query.getSize() - 1) / query.getSize()),
                query.getPage(),
                query.getSize());
    }

    private Map<UUID, Long> queueCounts(List<Slot> values, Instant now) {
        Map<UUID, Long> result = new HashMap<>();
        if (values.isEmpty()) return result;
        List<UUID> ids = new ArrayList<>();
        for (Slot slot : values) ids.add(slot.getId());
        for (Object[] row :
                waitlists.countActiveBySlots(
                        ids, now, WaitlistStatus.WAITING, WaitlistStatus.OFFERED))
            result.put((UUID) row[0], ((Number) row[1]).longValue());
        return result;
    }

    private Map<UUID, LecturerProfile> profileMap(List<User> values) {
        List<UUID> ids = new ArrayList<>();
        for (User user : values) ids.add(user.getId());
        Map<UUID, LecturerProfile> result = new HashMap<>();
        if (!ids.isEmpty())
            for (LecturerProfile profile : profiles.findAllById(ids))
                result.put(profile.getUserId(), profile);
        return result;
    }

    private LecturerResponse lecturerResponse(User user, LecturerProfile profile) {
        return new LecturerResponse(
                user.getId(),
                profile == null ? user.getId().toString() : profile.getSlug(),
                user.getFullName(),
                user.getDepartment(),
                profile == null ? null : profile.getPhotoUrl(),
                profile == null ? null : profile.getBlurb());
    }

    private User requireLecturer(UUID id) {
        User user =
                users.findById(id).orElseThrow(() -> new AppException(UserError.USER_NOT_FOUND));
        if (!user.isActive() || user.getRole() != UserRole.LECTURER)
            throw new AppException(UserError.USER_NOT_FOUND);
        return user;
    }

    private User requester(AccessIdentity jwt) {
        User user =
                users.findById(UUID.fromString(jwt.getSubject()))
                        .orElseThrow(() -> new AppException(AuthError.UNAUTHENTICATED));
        if (!AccountIdentity.matches(user, jwt)) throw new AppException(AuthError.UNAUTHENTICATED);
        return user;
    }

    private void requireStudent(User user) {
        if (user.getRole() != UserRole.STUDENT) throw new AppException(AuthError.ACCESS_DENIED);
    }

    private String text(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private String keyword(String value) {
        String cleaned = text(value);
        return cleaned == null
                ? null
                : "%"
                        + cleaned.toLowerCase(Locale.ROOT)
                                .replace("\\", "\\\\")
                                .replace("%", "\\%")
                                .replace("_", "\\_")
                        + "%";
    }
}
