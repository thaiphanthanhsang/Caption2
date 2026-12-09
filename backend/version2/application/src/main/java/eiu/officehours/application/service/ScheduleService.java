package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.mapper.ScheduleMapper;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

@Slf4j
@RequiredArgsConstructor
public class ScheduleService {
    private final ScheduleEntryRepository scheduleEntryRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CurrentUserService currentUserService;
    private final SemesterService semesterService;
    private final ScheduleMapper scheduleMapper;
    private final ZoneId institutionZone;
    private final DataAccess jdbcTemplate;
    private final SlotGenerationService slotGenerationService;

    @UnitOfWork(readOnly = true)
    public List<ScheduleBlockResponse> getEntries(
            AccessIdentity jwt, UUID ownerId, UUID semesterId) {
        UUID owner = resolveReadOwner(jwt, ownerId);
        Semester semester = semesterService.resolveSemester(semesterId);
        List<ScheduleBlockResponse> responses = new ArrayList<>();
        for (ScheduleEntry entry :
                scheduleEntryRepository
                        .findByUserIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
                                owner, semester.getId())) {
            responses.add(scheduleMapper.toScheduleBlockResponse(entry));
        }
        return responses;
    }

    @UnitOfWork(readOnly = true)
    public PageResponse<AdminScheduleEntryResponse> getAllEntries(
            UUID userId, UUID semesterId, UserRole role, String department, Pageable pageable) {
        Semester semester = semesterService.resolveSemester(semesterId);
        String roleName = null;
        if (role != null) roleName = role.name();
        Page<ScheduleEntry> page =
                scheduleEntryRepository.searchEntries(
                        semester.getId(),
                        userId,
                        roleName,
                        normalize(department),
                        PageRequest.of(
                                pageable.getPageNumber(),
                                Math.min(pageable.getPageSize(), 100),
                                Sort.by("dayOfWeek", "startTime", "id")));
        List<AdminScheduleEntryResponse> responses = new ArrayList<>();
        for (ScheduleEntry entry : page.getContent()) {
            responses.add(scheduleMapper.toAdminScheduleEntryResponse(entry));
        }
        return new PageResponse<>(
                responses,
                page.getTotalElements(),
                page.getTotalPages(),
                page.getNumber(),
                page.getSize());
    }

    @UnitOfWork
    public ScheduleBlockResponse createEntry(
            AccessIdentity jwt, UUID targetId, ScheduleEntryRequest request) {
        User owner = lockOwner(jwt, targetId);
        if (targetId != null && request.getSemesterId() == null) {
            throw new AppException(
                    ValidationError.VALIDATION_FAILED,
                    Map.of(
                            "errors",
                            List.of(
                                    ValidationItem.field(
                                            "semesterId",
                                            ValidationError.FIELD_REQUIRED,
                                            "Semester UUID is required for an admin write."))));
        }
        Semester semester = semesterService.resolveForScheduleWrite(request.getSemesterId());
        ScheduleEntry entry =
                ScheduleEntry.builder()
                        .user(owner)
                        .semester(semester)
                        .title(request.getTitle().strip())
                        .dayOfWeek(request.getDayOfWeek())
                        .startTime(LocalTime.parse(request.getStartTime()))
                        .endTime(LocalTime.parse(request.getEndTime()))
                        .room(normalize(request.getRoom()))
                        .lecturerName(normalize(request.getLecturerName()))
                        .notes(normalize(request.getNotes()))
                        .colorHue(request.getColorHue())
                        .source("MANUAL")
                        .build();
        ScheduleLocationType location = request.getLocationType();
        if (location == null) location = deriveLocation(entry.getRoom(), entry.getTitle());
        entry.setLocationType(location);
        validateTime(entry);
        checkDuplicate(entry, null);
        validateBookingConflicts(owner, semester, List.of(entry));
        scheduleEntryRepository.saveAndFlush(entry);
        regenerateSlotsAfterChange(owner);
        return scheduleMapper.toScheduleBlockResponse(entry);
    }

    @UnitOfWork
    public ScheduleBlockResponse updateEntry(
            AccessIdentity jwt, UUID id, ScheduleEntryUpdateRequest request) {
        UUID ownerId = findOwnerId(id);
        lockOwner(jwt, ownerId);
        ScheduleEntry entry =
                scheduleEntryRepository
                        .findById(id)
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                ScheduleEntryError.SCHEDULE_ENTRY_NOT_FOUND));
        Semester semester = semesterService.resolveForScheduleWrite(entry.getSemester().getId());
        if (request.getTitle() != null) entry.setTitle(request.getTitle().strip());
        if (request.getDayOfWeek() != null) entry.setDayOfWeek(request.getDayOfWeek());
        if (request.getStartTime() != null)
            entry.setStartTime(LocalTime.parse(request.getStartTime()));
        if (request.getEndTime() != null) entry.setEndTime(LocalTime.parse(request.getEndTime()));
        if (request.isRoomPresent()) entry.setRoom(normalize(request.getRoom()));
        if (request.isLecturerNamePresent())
            entry.setLecturerName(normalize(request.getLecturerName()));
        if (request.isNotesPresent()) entry.setNotes(normalize(request.getNotes()));
        if (request.isColorHuePresent()) entry.setColorHue(request.getColorHue());
        if (request.getLocationType() != null) entry.setLocationType(request.getLocationType());
        else if (request.isRoomPresent())
            entry.setLocationType(deriveLocation(entry.getRoom(), entry.getTitle()));
        validateTime(entry);
        checkDuplicate(entry, id);
        validateBookingConflicts(entry.getUser(), semester, List.of(entry));
        scheduleEntryRepository.saveAndFlush(entry);
        regenerateSlotsAfterChange(entry.getUser());
        return scheduleMapper.toScheduleBlockResponse(entry);
    }

    @UnitOfWork
    public void deleteEntry(AccessIdentity jwt, UUID id) {
        lockOwner(jwt, findOwnerId(id));
        ScheduleEntry entry =
                scheduleEntryRepository
                        .findById(id)
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                ScheduleEntryError.SCHEDULE_ENTRY_NOT_FOUND));
        semesterService.resolveForScheduleWrite(entry.getSemester().getId());
        scheduleEntryRepository.delete(entry);
        scheduleEntryRepository.flush();
        regenerateSlotsAfterChange(entry.getUser());
    }

    @UnitOfWork
    public DeletedCountResponse clearImported(AccessIdentity jwt, UUID targetId, UUID semesterId) {
        User owner = lockOwner(jwt, targetId);
        Semester semester = semesterService.resolveForScheduleWrite(semesterId);
        List<ScheduleEntry> deleted = new ArrayList<>();
        for (ScheduleEntry entry :
                scheduleEntryRepository
                        .findByUserIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
                                owner.getId(), semester.getId())) {
            if ("AAO_IMPORT".equals(entry.getSource())) deleted.add(entry);
        }
        scheduleEntryRepository.deleteAll(deleted);
        scheduleEntryRepository.flush();
        regenerateSlotsAfterChange(owner);
        log.info(
                "Imported timetable cleared: actor={}, owner={}, semester={}, count={}",
                jwt.getSubject(),
                owner.getId(),
                semester.getId(),
                deleted.size());
        return new DeletedCountResponse(deleted.size());
    }

    public UUID resolveReadOwner(AccessIdentity jwt, UUID targetId) {
        UUID actorId = UUID.fromString(jwt.getSubject());
        UUID ownerId = targetId;
        if (ownerId == null) ownerId = actorId;
        if (!actorId.equals(ownerId) && !"ADMIN".equals(jwt.getClaimAsString("role"))) {
            throw new AppException(AuthError.ACCESS_DENIED);
        }
        User owner =
                userRepository
                        .findById(ownerId)
                        .orElseThrow(() -> new AppException(UserError.USER_NOT_FOUND));
        if (owner.getRole() == UserRole.ADMIN)
            throw new AppException(ScheduleEntryError.INVALID_SCHEDULE_OWNER);
        return ownerId;
    }

    // CẦN GIỮ: gọi trong transaction. Chỉ lấy owner ID trước khóa; đọc role/active sau khóa.
    // Target không phải ADMIN nên không có hai admin đồng thời khóa chéo actor/owner.
    public User lockOwner(AccessIdentity jwt, UUID targetId) {
        // Cùng khóa với admin user mutation ở P3, tránh khóa chéo khi một owner
        // vừa được nâng lên ADMIN trong lúc admin khác thao tác hộ.
        if ("ADMIN".equals(jwt.getClaimAsString("role"))) {
            jdbcTemplate.execute("ScheduleService.lockOwner.1");
        }
        User actor = currentUserService.lock(jwt);
        UUID ownerId = targetId;
        if (ownerId == null) ownerId = actor.getId();
        if (!ownerId.equals(actor.getId()) && actor.getRole() != UserRole.ADMIN) {
            throw new AppException(AuthError.ACCESS_DENIED);
        }
        User owner = actor;
        if (!ownerId.equals(actor.getId())) {
            // Kiểm role trước khi lock để không khóa chéo hai admin. Kiểm lại sau lock
            // vì role có thể vừa bị đổi trong lúc chờ.
            UserRole targetRole =
                    userRepository
                            .findRoleById(ownerId)
                            .orElseThrow(() -> new AppException(UserError.USER_NOT_FOUND));
            if (targetRole == UserRole.ADMIN)
                throw new AppException(ScheduleEntryError.INVALID_SCHEDULE_OWNER);
            owner =
                    userRepository
                            .findLockedById(ownerId)
                            .orElseThrow(() -> new AppException(UserError.USER_NOT_FOUND));
        }
        if (owner.getRole() == UserRole.ADMIN)
            throw new AppException(ScheduleEntryError.INVALID_SCHEDULE_OWNER);
        if (!owner.isActive()) throw new AppException(UserError.USER_INACTIVE);
        return owner;
    }

    // Lịch nhập là mẫu tuần. dateLabel chỉ để hiển thị, không giới hạn còn một ngày.
    // Chỉ một query lấy commitments rồi kiểm cả batch, tránh 2000 query cho 2000 rows.
    public void validateBookingConflicts(
            User owner, Semester semester, List<ScheduleEntry> entries) {
        Instant from = semester.getStartDate().atStartOfDay(institutionZone).toInstant();
        Instant to = semester.getEndDate().plusDays(1).atStartOfDay(institutionZone).toInstant();
        List<BookingStatus> statuses = List.of(BookingStatus.CONFIRMED);
        if (owner.getRole() == UserRole.LECTURER)
            statuses = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);
        List<Slot> commitments =
                bookingRepository.findScheduleCommitments(owner.getId(), from, to, statuses);
        for (Slot slot : commitments) {
            LocalDate first = slot.getStartAt().atZone(institutionZone).toLocalDate();
            LocalDate last = slot.getEndAt().atZone(institutionZone).toLocalDate();
            if (first.isBefore(semester.getStartDate())) first = semester.getStartDate();
            if (last.isAfter(semester.getEndDate())) last = semester.getEndDate();
            for (ScheduleEntry entry : entries) {
                LocalDate firstOccurrence =
                        first.with(
                                TemporalAdjusters.nextOrSame(DayOfWeek.of(entry.getDayOfWeek())));
                for (LocalDate day = firstOccurrence; !day.isAfter(last); day = day.plusWeeks(1)) {
                    Instant start =
                            day.atTime(entry.getStartTime()).atZone(institutionZone).toInstant();
                    Instant end =
                            day.atTime(entry.getEndTime()).atZone(institutionZone).toInstant();
                    if (start.isBefore(slot.getEndAt()) && end.isAfter(slot.getStartAt())) {
                        throw new AppException(ScheduleEntryError.SCHEDULE_CONFLICT);
                    }
                }
            }
        }
    }

    public ScheduleLocationType deriveLocation(String room, String title) {
        String description =
                (Objects.toString(room, "") + " " + Objects.toString(title, ""))
                        .toUpperCase(Locale.ROOT);
        if (description.contains("ONLINE")
                || description.contains("ZOOM")
                || description.contains("MEET.GOOGLE")) return ScheduleLocationType.ONLINE;
        if (description.contains("LAB")) return ScheduleLocationType.LAB;
        if (room == null || room.isBlank()) return ScheduleLocationType.OTHER;
        return ScheduleLocationType.ROOM;
    }

    public String normalize(String value) {
        if (value == null || value.isBlank()) return null;
        return value.strip();
    }

    // Caller đã khóa user/catalog và đang ở cùng transaction với thay đổi timetable.
    public void regenerateSlotsAfterChange(User owner) {
        if (owner.getRole() == UserRole.LECTURER) slotGenerationService.regenerate(owner);
    }

    private UUID findOwnerId(UUID id) {
        return scheduleEntryRepository
                .findOwnerId(id)
                .orElseThrow(() -> new AppException(ScheduleEntryError.SCHEDULE_ENTRY_NOT_FOUND));
    }

    private void validateTime(ScheduleEntry entry) {
        if (!entry.getEndTime().isAfter(entry.getStartTime()))
            throw new AppException(ScheduleEntryError.INVALID_SCHEDULE_RANGE);
    }

    private void checkDuplicate(ScheduleEntry entry, UUID excludedId) {
        if (scheduleEntryRepository.existsDuplicate(
                entry.getUser().getId(),
                entry.getSemester().getId(),
                entry.getDayOfWeek(),
                entry.getStartTime(),
                entry.getEndTime(),
                entry.getSubjectCode(),
                excludedId)) {
            throw new AppException(ScheduleEntryError.DUPLICATE_SCHEDULE_ENTRY);
        }
    }
}
