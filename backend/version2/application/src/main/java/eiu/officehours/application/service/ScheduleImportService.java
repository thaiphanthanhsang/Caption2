package eiu.officehours.application.service;

import eiu.officehours.application.dto.request.*;
import eiu.officehours.application.dto.response.*;
import eiu.officehours.application.pagination.*;
import eiu.officehours.application.port.*;
import eiu.officehours.application.port.repository.*;
import eiu.officehours.application.validation.ScheduleImportValidator;
import eiu.officehours.domain.enums.*;
import eiu.officehours.domain.model.*;

import lombok.RequiredArgsConstructor;

import tools.jackson.databind.JsonNode;

import java.time.*;
import java.util.*;

@RequiredArgsConstructor
public class ScheduleImportService {
    private final ScheduleImportValidator scheduleImportValidator;
    private final ScheduleService scheduleService;
    private final SemesterService semesterService;
    private final ScheduleEntryRepository scheduleEntryRepository;
    private final ScheduleImportRepository scheduleImportRepository;
    private final UserRepository userRepository;
    private final Clock clock;

    @UnitOfWork
    public ScheduleBatchResponse importBatch(AccessIdentity jwt, UUID targetId, JsonNode body) {
        ScheduleBatchRequest request = scheduleImportValidator.validate(body);
        User owner = scheduleService.lockOwner(jwt, targetId);
        Semester semester = semesterService.resolveForScheduleWrite(request.getSemesterId());
        List<ScheduleEntry> existing =
                scheduleEntryRepository
                        .findByUserIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
                                owner.getId(), semester.getId());
        List<ScheduleEntry> removed = new ArrayList<>();
        Set<List<Object>> knownKeys = new HashSet<>();
        for (ScheduleEntry entry : existing) {
            if (request.getMode() == ImportMode.REPLACE && "AAO_IMPORT".equals(entry.getSource())) {
                removed.add(entry);
            } else {
                knownKeys.add(dedupKey(entry));
            }
        }
        List<ScheduleEntry> inserted = new ArrayList<>();
        for (TimetableRowRequest row : request.getRows()) {
            ScheduleEntry entry = createImportedEntry(owner, semester, row);
            if (knownKeys.add(dedupKey(entry))) inserted.add(entry);
        }
        // CẦN GIỮ: kiểm hết trước khi xóa. Một row đè booking làm rollback cả batch.
        scheduleService.validateBookingConflicts(owner, semester, inserted);
        scheduleEntryRepository.deleteAll(removed);
        // Hibernate có thể INSERT trước DELETE. Flush bước xóa để không đụng unique key
        // khi REPLACE nhập lại đúng các row cũ; transaction vẫn chưa commit ở đây.
        scheduleEntryRepository.flush();
        int skipped = request.getRows().size() - inserted.size();
        ScheduleImport batch =
                ScheduleImport.builder()
                        .semester(semester)
                        .uploadedBy(owner)
                        .targetUser(null)
                        .sourceFiles(request.getSourceFiles())
                        .mode(request.getMode())
                        .status(ImportStatus.COMPLETED)
                        .rowsProcessed(request.getRows().size())
                        .rowsAdded(inserted.size())
                        .rowsSkipped(skipped)
                        .rowsReplaced(removed.size())
                        .createdAt(clock.instant())
                        .completedAt(clock.instant())
                        .build();
        if (!owner.getId().toString().equals(jwt.getSubject())) {
            batch.setUploadedBy(userRepository.getReferenceById(UUID.fromString(jwt.getSubject())));
            batch.setTargetUser(owner);
        }
        scheduleImportRepository.save(batch);
        for (ScheduleEntry entry : inserted) entry.setImportBatch(batch);
        scheduleEntryRepository.saveAll(inserted);
        scheduleEntryRepository.flush();
        scheduleService.regenerateSlotsAfterChange(owner);
        return new ScheduleBatchResponse(
                batch.getId(), request.getMode(), inserted.size(), skipped, removed.size());
    }

    @UnitOfWork(readOnly = true)
    public List<ScheduleImportResponse> getOwnerHistory(
            AccessIdentity jwt, UUID ownerId, UUID semesterId) {
        UUID owner = scheduleService.resolveReadOwner(jwt, ownerId);
        Semester semester = semesterService.resolveSemester(semesterId);
        List<ScheduleImportResponse> responses = new ArrayList<>();
        for (ScheduleImport batch :
                scheduleImportRepository.findOwnerHistory(owner, semester.getId())) {
            responses.add(toResponse(batch, false));
        }
        return responses;
    }

    @UnitOfWork(readOnly = true)
    public PageResponse<ScheduleImportResponse> getAllHistory(
            UUID ownerId, UUID semesterId, Pageable pageable) {
        Page<ScheduleImport> page =
                scheduleImportRepository.searchHistory(
                        ownerId,
                        semesterId,
                        PageRequest.of(
                                pageable.getPageNumber(),
                                Math.min(pageable.getPageSize(), 100),
                                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.asc("id"))));
        List<ScheduleImportResponse> responses = new ArrayList<>();
        for (ScheduleImport batch : page.getContent()) responses.add(toResponse(batch, true));
        return new PageResponse<>(
                responses,
                page.getTotalElements(),
                page.getTotalPages(),
                page.getNumber(),
                page.getSize());
    }

    private ScheduleEntry createImportedEntry(
            User owner, Semester semester, TimetableRowRequest row) {
        String subjectCode = scheduleService.normalize(row.getSubjectCode());
        String subjectName = scheduleService.normalize(row.getSubjectName());
        String title = subjectName;
        if (title == null) title = "Timetable entry";
        if (subjectCode != null) title += " (" + subjectCode + ")";
        return ScheduleEntry.builder()
                .user(owner)
                .semester(semester)
                .title(title)
                .subjectCode(subjectCode)
                .subjectName(subjectName)
                .groupCode(scheduleService.normalize(row.getGroup()))
                .dateLabel(row.getDate())
                .dayOfWeek(scheduleImportValidator.dayOfWeek(row.getDay()))
                .startTime(LocalTime.parse(row.getStartTime()))
                .endTime(LocalTime.parse(row.getEndTime()))
                .room(scheduleService.normalize(row.getRoom()))
                .lecturerName(scheduleService.normalize(row.getLecturerName()))
                .locationType(scheduleService.deriveLocation(row.getRoom(), title))
                .source("AAO_IMPORT")
                .build();
    }

    private List<Object> dedupKey(ScheduleEntry entry) {
        // Arrays.asList cho phép subjectCode=null, đúng với NULLS NOT DISTINCT của DB.
        // Mỗi lần import đã khóa một owner và chỉ xử lý một semester.
        return Arrays.asList(
                entry.getDayOfWeek(),
                entry.getStartTime(),
                entry.getEndTime(),
                entry.getSubjectCode());
    }

    private ScheduleImportResponse toResponse(ScheduleImport batch, boolean admin) {
        String status = "FAILED";
        if (batch.getStatus() == ImportStatus.COMPLETED) status = "SUCCESS";
        UUID uploadedBy = null;
        UUID targetUserId = null;
        if (admin) {
            uploadedBy = batch.getUploadedBy().getId();
            targetUserId = uploadedBy;
            if (batch.getTargetUser() != null) targetUserId = batch.getTargetUser().getId();
        }
        return new ScheduleImportResponse(
                batch.getId(),
                batch.getCreatedAt(),
                batch.getMode(),
                batch.getSourceFiles(),
                batch.getRowsAdded(),
                batch.getRowsSkipped(),
                batch.getRowsReplaced(),
                status,
                uploadedBy,
                targetUserId);
    }
}
