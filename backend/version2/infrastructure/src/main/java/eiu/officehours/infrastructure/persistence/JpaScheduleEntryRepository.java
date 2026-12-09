package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.ScheduleEntry;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data tự sinh CRUD từ JpaRepository; thêm query khi triển khai service của phần này. */
public interface JpaScheduleEntryRepository extends JpaRepository<ScheduleEntry, UUID> {
    @EntityGraph(attributePaths = {"semester"})
    @Query(
            """
            select entry from ScheduleEntry entry where entry.user.id in :ownerIds
              and entry.semester.startDate<:toDate and entry.semester.endDate>=:fromDate
            """)
    List<ScheduleEntry> findForConflictCheck(
            @Param("ownerIds") List<UUID> ownerIds,
            @Param("fromDate") java.time.LocalDate fromDate,
            @Param("toDate") java.time.LocalDate toDate);

    @EntityGraph(attributePaths = {"semester"})
    List<ScheduleEntry> findByUserId(UUID userId);

    List<ScheduleEntry> findByUserIdAndSemesterIdOrderByDayOfWeekAscStartTimeAscIdAsc(
            UUID userId, UUID semesterId);

    @Query("select entry.user.id from ScheduleEntry entry where entry.id=:id")
    Optional<UUID> findOwnerId(@Param("id") UUID id);

    @Query(
            """
            select count(entry)>0 from ScheduleEntry entry
            where entry.user.id=:userId and entry.semester.id=:semesterId
              and entry.dayOfWeek=:day and entry.startTime=:start and entry.endTime=:end
              and ((:subject is null and entry.subjectCode is null) or entry.subjectCode=:subject)
              and (:excludedId is null or entry.id<>:excludedId)
            """)
    boolean existsDuplicate(
            @Param("userId") UUID userId,
            @Param("semesterId") UUID semesterId,
            @Param("day") int day,
            @Param("start") LocalTime start,
            @Param("end") LocalTime end,
            @Param("subject") String subject,
            @Param("excludedId") UUID excludedId);

    // Admin DTO đọc tên/role owner; tải cùng query để tránh một query phụ cho mỗi entry.
    @EntityGraph(attributePaths = {"user"})
    @Query(
            """
            select entry from ScheduleEntry entry
            where entry.semester.id=:semesterId
              and (:userId is null or entry.user.id=:userId)
              and (:role is null or cast(entry.user.role as string)=:role)
              and (:department is null or entry.user.department=:department)
            """)
    Page<ScheduleEntry> searchEntries(
            @Param("semesterId") UUID semesterId,
            @Param("userId") UUID userId,
            @Param("role") String role,
            @Param("department") String department,
            Pageable pageable);
}
