package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.mapper.AvailabilityMapper;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.validation.AvailabilityValidator;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import java.time.*;
import java.util.*;

@RequiredArgsConstructor
public class AvailabilityService {
    private final AvailabilityRuleRepository ruleRepository;
    private final AvailabilityExceptionRepository exceptionRepository;
    private final ScheduleEntryRepository scheduleEntryRepository;
    private final UserRepository userRepository;
    private final BookingRepository bookingRepository;
    private final CurrentUserService currentUserService;
    private final SemesterService semesterService;
    private final SlotGenerationService slotGenerationService;
    private final AvailabilityValidator availabilityValidator;
    private final AvailabilityMapper availabilityMapper;
    private final DataAccess jdbcTemplate;
    private final Clock clock;
    private final ZoneId institutionZone;

    @UnitOfWork(readOnly = true)
    public List<AvailabilityRuleResponse> getRules(
            AccessIdentity jwt, UUID lecturerId, UUID semesterId) {
        requireLecturer(lecturerId);
        Semester semester = semesterService.resolveSemester(semesterId);
        List<AvailabilityRuleResponse> responses = new ArrayList<>();
        for (AvailabilityRule rule :
                ruleRepository.findByLecturerIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
                        lecturerId, semester.getId())) {
            responses.add(toRuleResponse(jwt, rule));
        }
        return responses;
    }

    @UnitOfWork(readOnly = true)
    public List<AvailabilityExceptionResponse> getExceptions(
            AccessIdentity jwt, UUID lecturerId, UUID semesterId) {
        requireLecturer(lecturerId);
        Semester semester = semesterService.resolveSemester(semesterId);
        List<AvailabilityExceptionResponse> responses = new ArrayList<>();
        for (AvailabilityException exception :
                exceptionRepository
                        .findByLecturerIdAndExceptionDateBetweenOrderByExceptionDateAscStartTimeAscIdAsc(
                                lecturerId, semester.getStartDate(), semester.getEndDate())) {
            responses.add(toExceptionResponse(jwt, exception));
        }
        return responses;
    }

    @UnitOfWork
    public AvailabilityRuleResponse createRule(
            AccessIdentity jwt, UUID lecturerId, AvailabilityRuleCreateRequest request) {
        User lecturer = lockLecturer(jwt, lecturerId);
        Semester semester = semesterService.resolveForScheduleWrite(request.getSemesterId());
        AvailabilityRule rule =
                AvailabilityRule.builder()
                        .lecturer(lecturer)
                        .semester(semester)
                        .dayOfWeek(request.getDayOfWeek())
                        .startTime(LocalTime.parse(request.getStartTime()))
                        .endTime(LocalTime.parse(request.getEndTime()))
                        .slotMinutes(request.getSlotLengthMinutes())
                        .capacity(request.getCapacity())
                        .effectiveFrom(request.getEffectiveFrom())
                        .effectiveTo(request.getEffectiveTo())
                        .meetingUrl(normalizeMeetingUrl(request.getMeetingUrl()))
                        .createdAt(clock.instant())
                        .build();
        availabilityValidator.validateRule(rule);
        ruleRepository.saveAndFlush(rule);
        slotGenerationService.regenerate(lecturer);
        return toRuleResponse(jwt, rule);
    }

    @UnitOfWork
    public AvailabilityRuleResponse updateRule(
            AccessIdentity jwt, UUID id, AvailabilityRuleUpdateRequest request) {
        UUID owner =
                ruleRepository
                        .findOwnerId(id)
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                AvailabilityRuleError.AVAILABILITY_RULE_NOT_FOUND));
        User lecturer = lockLecturer(jwt, owner);
        semesterService.lockForScheduling();
        AvailabilityRule rule = findRule(id);
        if (request.getCapacity() != null) rule.setCapacity(request.getCapacity());
        if (request.getDayOfWeek() != null) rule.setDayOfWeek(request.getDayOfWeek());
        if (request.getStartTime() != null)
            rule.setStartTime(LocalTime.parse(request.getStartTime()));
        if (request.getEndTime() != null) rule.setEndTime(LocalTime.parse(request.getEndTime()));
        if (request.getSlotLengthMinutes() != null)
            rule.setSlotMinutes(request.getSlotLengthMinutes());
        if (request.getEffectiveFrom() != null) rule.setEffectiveFrom(request.getEffectiveFrom());
        if (request.isEffectiveToPresent()) rule.setEffectiveTo(request.getEffectiveTo());
        if (request.isMeetingUrlPresent())
            rule.setMeetingUrl(normalizeMeetingUrl(request.getMeetingUrl()));
        availabilityValidator.validateRule(rule);
        ruleRepository.saveAndFlush(rule);
        slotGenerationService.regenerate(lecturer);
        return toRuleResponse(jwt, rule);
    }

    @UnitOfWork
    public void deleteRule(AccessIdentity jwt, UUID id) {
        UUID owner =
                ruleRepository
                        .findOwnerId(id)
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                AvailabilityRuleError.AVAILABILITY_RULE_NOT_FOUND));
        User lecturer = lockLecturer(jwt, owner);
        semesterService.lockForScheduling();
        AvailabilityRule rule = findRule(id);
        // Loại nguồn khỏi kế hoạch trước khi xóa parent để còn nhận diện đúng slot đang quản lý.
        slotGenerationService.regenerate(lecturer, id, null);
        ruleRepository.delete(rule);
        ruleRepository.flush();
    }

    @UnitOfWork
    public AvailabilityExceptionResponse createException(
            AccessIdentity jwt, UUID lecturerId, AvailabilityExceptionCreateRequest request) {
        User lecturer = lockLecturer(jwt, lecturerId);
        Semester semester = semesterService.resolveForScheduleWrite(request.getSemesterId());
        LocalDate date = request.getDate();
        if (date.isBefore(semester.getStartDate()) || date.isAfter(semester.getEndDate())) {
            throw new AppException(AvailabilityExceptionError.EXCEPTION_OUTSIDE_SEMESTER);
        }
        LocalTime start = LocalTime.parse(request.getStartTime());
        LocalTime end = LocalTime.parse(request.getEndTime());
        availabilityValidator.validateTime(start, end);
        String meetingUrl = normalizeMeetingUrl(request.getMeetingUrl());
        availabilityValidator.validateMeetingUrl(meetingUrl);
        if (request.getType() == ExceptionType.BLOCK) {
            if (request.getCapacity() != 1)
                throw new AppException(AvailabilityExceptionError.BLOCK_CAPACITY_NOT_ALLOWED);
            if (meetingUrl != null)
                throw new AppException(AvailabilityExceptionError.BLOCK_MEETING_URL_NOT_ALLOWED);
            Instant from = date.atTime(start).atZone(institutionZone).toInstant();
            Instant to = date.atTime(end).atZone(institutionZone).toInstant();
            // BLOCK có thể bắt đầu trước now. Không để một cuộc hẹn đã kết thúc
            // ở đầu khoảng làm cấm việc block phần giờ tương lai còn lại.
            if (from.isBefore(clock.instant())) from = clock.instant();
            if (to.isAfter(clock.instant())
                    && bookingRepository.hasLecturerCommitment(
                            lecturerId,
                            from,
                            to,
                            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED))) {
                throw new AppException(AvailabilityRuleError.AVAILABILITY_HAS_BOOKINGS);
            }
        } else if (slotGenerationService.busy(
                scheduleEntryRepository.findByUserId(lecturerId), date, start, end)) {
            throw new AppException(ScheduleEntryError.SCHEDULE_CONFLICT);
        }
        AvailabilityException exception =
                AvailabilityException.builder()
                        .lecturer(lecturer)
                        .exceptionDate(date)
                        .capacity(request.getCapacity())
                        .type(request.getType())
                        .startTime(start)
                        .endTime(end)
                        .reason(normalize(request.getReason()))
                        .meetingUrl(meetingUrl)
                        .createdAt(clock.instant())
                        .build();
        exceptionRepository.saveAndFlush(exception);
        slotGenerationService.regenerate(lecturer);
        return toExceptionResponse(jwt, exception);
    }

    @UnitOfWork
    public void deleteException(AccessIdentity jwt, UUID id) {
        UUID owner =
                exceptionRepository
                        .findOwnerId(id)
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                AvailabilityExceptionError
                                                        .AVAILABILITY_EXCEPTION_NOT_FOUND));
        User lecturer = lockLecturer(jwt, owner);
        semesterService.lockForScheduling();
        AvailabilityException exception =
                exceptionRepository
                        .findById(id)
                        .orElseThrow(
                                () ->
                                        new AppException(
                                                AvailabilityExceptionError
                                                        .AVAILABILITY_EXCEPTION_NOT_FOUND));
        slotGenerationService.regenerate(lecturer, null, id);
        exceptionRepository.delete(exception);
        exceptionRepository.flush();
    }

    @UnitOfWork
    public SlotRegenerationResponse regenerate(AccessIdentity jwt, UUID lecturerId) {
        User lecturer = lockLecturer(jwt, lecturerId);
        semesterService.lockForScheduling();
        return slotGenerationService.regenerate(lecturer);
    }

    private User lockLecturer(AccessIdentity jwt, UUID id) {
        // CẦN GIỮ: cùng thứ tự với P3/P4, admin advisory → actor → lecturer → catalog → slot.
        if ("ADMIN".equals(jwt.getClaimAsString("role")))
            jdbcTemplate.execute("AvailabilityService.lockLecturer.1");
        User actor = currentUserService.lock(jwt);
        if (!actor.getId().equals(id) && actor.getRole() != UserRole.ADMIN)
            throw new AppException(AuthError.ACCESS_DENIED);
        User lecturer = actor;
        if (!actor.getId().equals(id)) {
            // Scalar role query trước lock không đưa entity user cũ vào persistence context.
            requireLecturer(id);
            lecturer =
                    userRepository
                            .findLockedById(id)
                            .orElseThrow(
                                    () ->
                                            new AppException(
                                                    LecturerProfileError.LECTURER_NOT_FOUND));
        }
        if (lecturer.getRole() != UserRole.LECTURER)
            throw new AppException(LecturerProfileError.LECTURER_NOT_FOUND);
        if (!lecturer.isActive()) throw new AppException(UserError.USER_INACTIVE);
        return lecturer;
    }

    private void requireLecturer(UUID id) {
        UserRole role =
                userRepository
                        .findRoleById(id)
                        .orElseThrow(
                                () -> new AppException(LecturerProfileError.LECTURER_NOT_FOUND));
        if (role != UserRole.LECTURER)
            throw new AppException(LecturerProfileError.LECTURER_NOT_FOUND);
    }

    private AvailabilityRule findRule(UUID id) {
        return ruleRepository
                .findById(id)
                .orElseThrow(
                        () -> new AppException(AvailabilityRuleError.AVAILABILITY_RULE_NOT_FOUND));
    }

    private AvailabilityRuleResponse toRuleResponse(AccessIdentity jwt, AvailabilityRule rule) {
        AvailabilityRuleResponse response = availabilityMapper.toRuleResponse(rule);
        LocalDate today = clock.instant().atZone(institutionZone).toLocalDate();
        LocalDate last = rule.getEffectiveTo();
        if (last == null) last = rule.getSemester().getEndDate();
        response.setActive(!today.isBefore(rule.getEffectiveFrom()) && !today.isAfter(last));
        if (canSeePrivateDetails(jwt, rule.getLecturer().getId()))
            response.setMeetingUrl(rule.getMeetingUrl());
        return response;
    }

    private AvailabilityExceptionResponse toExceptionResponse(
            AccessIdentity jwt, AvailabilityException exception) {
        AvailabilityExceptionResponse response = availabilityMapper.toExceptionResponse(exception);
        if (canSeePrivateDetails(jwt, exception.getLecturer().getId())) {
            response.setMeetingUrl(exception.getMeetingUrl());
            response.setReason(exception.getReason());
        }
        return response;
    }

    private boolean canSeePrivateDetails(AccessIdentity jwt, UUID ownerId) {
        return ownerId.toString().equals(jwt.getSubject())
                || "ADMIN".equals(jwt.getClaimAsString("role"));
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) return null;
        return value.strip();
    }

    private String normalizeMeetingUrl(String value) {
        String url = normalize(value);
        if (url != null && url.regionMatches(true, 0, "https://", 0, 8))
            return "https://" + url.substring(8);
        return url;
    }
}
