package eiu.officehours.application.port.repository;

import eiu.officehours.application.pagination.*;
import eiu.officehours.domain.model.ScheduleEntry;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ScheduleEntryRepository extends EntityStore<ScheduleEntry, UUID> {

    List<ScheduleEntry> findForConflictCheck(
            List<UUID> ownerIds, java.time.LocalDate fromDate, java.time.LocalDate toDate);

    List<ScheduleEntry> findByUserId(UUID userId);

    List<ScheduleEntry> findByUserIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
            UUID userId, UUID semesterId);

    Optional<UUID> findOwnerId(UUID id);

    boolean existsDuplicate(
            UUID userId,
            UUID semesterId,
            int day,
            LocalTime start,
            LocalTime end,
            String subject,
            UUID excludedId);

    Page<ScheduleEntry> searchEntries(
            UUID semesterId, UUID userId, String role, String department, Pageable pageable);
}
