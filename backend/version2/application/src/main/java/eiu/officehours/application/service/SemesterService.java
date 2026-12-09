package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.SemesterResponse;
import eiu.officehours.application.mapper.ScheduleMapper;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.SemesterRepository;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.error.AppException;
import eiu.officehours.domain.error.categories.*;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.util.*;

@RequiredArgsConstructor
public class SemesterService {
    private final SemesterRepository semesterRepository;
    private final CurrentUserService currentUserService;
    private final ScheduleMapper scheduleMapper;
    private final DataAccess jdbcTemplate;
    private final java.time.ZoneId institutionZone;

    public Semester resolveForSlot(Slot slot) {
        if (slot.getRule() != null) return slot.getRule().getSemester();
        LocalDate from = slot.getStartAt().atZone(institutionZone).toLocalDate();
        LocalDate to = slot.getEndAt().minusNanos(1).atZone(institutionZone).toLocalDate();
        List<Semester> matches =
                semesterRepository
                        .findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByIsActiveDescStartDateDescIdAsc(
                                from, to);
        if (matches.isEmpty()) throw new AppException(SemesterError.SEMESTER_NOT_FOUND);
        return matches.get(0);
    }

    @UnitOfWork(readOnly = true)
    public List<SemesterResponse> getSemesters() {
        List<SemesterResponse> responses = new ArrayList<>();
        for (Semester semester : semesterRepository.findAllByOrderByStartDateDescIdAsc()) {
            responses.add(scheduleMapper.toSemesterResponse(semester));
        }
        return responses;
    }

    @UnitOfWork(readOnly = true)
    public SemesterResponse getActiveSemester() {
        return scheduleMapper.toSemesterResponse(resolveSemester(null));
    }

    public Semester resolveSemester(UUID id) {
        if (id == null) {
            return semesterRepository
                    .findByIsActiveTrue()
                    .orElseThrow(() -> new AppException(SemesterError.ACTIVE_SEMESTER_NOT_FOUND));
        }
        return semesterRepository
                .findById(id)
                .orElseThrow(() -> new AppException(SemesterError.SEMESTER_NOT_FOUND));
    }

    // CẦN GIỮ: gọi trong transaction SAU khi khóa actor/owner.
    // Nhiều user có thể import song song (khóa chia sẻ), còn sửa/xóa/activate semester
    // phải đợi mọi mutation timetable kết thúc (khóa độc quyền cùng key).
    public Semester resolveForScheduleWrite(UUID id) {
        lockForScheduling();
        return resolveSemester(id);
    }

    // Dùng khi tính lại nhiều semester hoặc xóa exception; không cần active semester tồn tại.
    public void lockForScheduling() {
        jdbcTemplate.execute("SemesterService.lockForScheduling.1");
    }

    @UnitOfWork
    public SemesterResponse createSemester(AccessIdentity jwt, SemesterCreateRequest request) {
        lockSemesterChanges(jwt);
        validateDates(request.getStartDate(), request.getEndDate());
        Semester semester =
                Semester.builder()
                        .name(request.getName().strip())
                        .startDate(request.getStartDate())
                        .endDate(request.getEndDate())
                        .build();
        return scheduleMapper.toSemesterResponse(semesterRepository.save(semester));
    }

    @UnitOfWork
    public SemesterResponse updateSemester(
            AccessIdentity jwt, UUID id, SemesterUpdateRequest request) {
        lockSemesterChanges(jwt);
        Semester semester = resolveSemester(id);
        LocalDate start = semester.getStartDate();
        LocalDate end = semester.getEndDate();
        if (request.getStartDate() != null) start = request.getStartDate();
        if (request.getEndDate() != null) end = request.getEndDate();
        validateDates(start, end);
        boolean changedDates =
                !start.equals(semester.getStartDate()) || !end.equals(semester.getEndDate());
        if (changedDates && semesterRepository.hasDependencies(id)) {
            throw new AppException(SemesterError.SEMESTER_HAS_DEPENDENCIES);
        }
        if (request.getName() != null) semester.setName(request.getName().strip());
        semester.setStartDate(start);
        semester.setEndDate(end);
        return scheduleMapper.toSemesterResponse(semesterRepository.save(semester));
    }

    @UnitOfWork
    public SemesterResponse activateSemester(AccessIdentity jwt, UUID id) {
        lockSemesterChanges(jwt);
        resolveSemester(id);
        // Flush bước tắt trước khi bật: unique partial index không cho hai semester active.
        // Query bulk clear persistence context, nên đọc lại entity sau khi chạy query.
        semesterRepository.deactivateAll();
        Semester semester = resolveSemester(id);
        semester.setActive(true);
        return scheduleMapper.toSemesterResponse(semesterRepository.save(semester));
    }

    @UnitOfWork
    public void deleteSemester(AccessIdentity jwt, UUID id) {
        lockSemesterChanges(jwt);
        Semester semester = resolveSemester(id);
        if (semesterRepository.hasDependencies(id)) {
            throw new AppException(SemesterError.SEMESTER_HAS_DEPENDENCIES);
        }
        semesterRepository.delete(semester);
    }

    private void lockSemesterChanges(AccessIdentity jwt) {
        jdbcTemplate.execute("SemesterService.lockSemesterChanges.1");
        User actor = currentUserService.lock(jwt);
        if (actor.getRole() != UserRole.ADMIN) throw new AppException(AuthError.ACCESS_DENIED);
        jdbcTemplate.execute("SemesterService.lockSemesterChanges.2");
    }

    private void validateDates(LocalDate start, LocalDate end) {
        if (!end.isAfter(start)) throw new AppException(SemesterError.INVALID_SEMESTER_RANGE);
    }
}
