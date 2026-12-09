package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.Slot;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Spring Data tự sinh CRUD từ JpaRepository; thêm query khi triển khai service của phần này. */
public interface JpaSlotRepository extends JpaRepository<Slot, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select slot from Slot slot where slot.id=:id")
    java.util.Optional<Slot> findLockedById(@Param("id") UUID id);

    // CẦN GIỮ: LEFT JOIN giữ ADD/legacy không có rule. Filter status nullable dùng
    // String + cast vì PostgreSQL không suy được kiểu named-enum NULL trong IS NULL.
    @EntityGraph(attributePaths = {"lecturer", "rule", "rule.semester", "exception"})
    @Query(
            """
            select slot from Slot slot left join slot.rule sourceRule
            where slot.lecturer.role=:lecturerRole and slot.lecturer.isActive=true
              and slot.startAt>=:from and slot.endAt<=:to
              and (:lecturerId is null or slot.lecturer.id=:lecturerId)
              and (:department is null or slot.lecturer.department=:department)
              and (:keyword is null or lower(slot.lecturer.fullName) like :keyword escape '\\'
                   or lower(slot.lecturer.department) like :keyword escape '\\')
              and (:status is null or cast(slot.status as string)=:status)
              and (sourceRule is null or sourceRule.semester.id=:semesterId)
              and (:includeUnavailable=true or (slot.published=true and slot.status=:openStatus and slot.startAt>:now))
            """)
    org.springframework.data.domain.Slice<Slot> findDiscoveryCandidates(
            @Param("lecturerRole") eiu.officehours.domain.enums.UserRole lecturerRole,
            @Param("from") Instant from,
            @Param("to") Instant to,
            @Param("semesterId") UUID semesterId,
            @Param("lecturerId") UUID lecturerId,
            @Param("department") String department,
            @Param("keyword") String keyword,
            @Param("status") String status,
            @Param("includeUnavailable") boolean includeUnavailable,
            @Param("openStatus") eiu.officehours.domain.enums.SlotStatus openStatus,
            @Param("now") Instant now,
            org.springframework.data.domain.Pageable pageable);

    @EntityGraph(attributePaths = {"lecturer", "rule", "rule.semester", "exception"})
    @Query("select slot from Slot slot where slot.id=:id")
    java.util.Optional<Slot> findDetailById(@Param("id") UUID id);

    // CẦN GIỮ: user đã khóa trước slot, thứ tự slot ổn định để nhiều mutation không khóa chéo.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            "select slot from Slot slot where slot.lecturer.id=:lecturerId and slot.endAt>:now"
                    + " order by slot.startAt, slot.id")
    List<Slot> findFutureForUpdate(@Param("lecturerId") UUID lecturerId, @Param("now") Instant now);

    // Không chỉ booking CONFIRMED: canceled booking và waitlist cũ cũng là lịch sử phải giữ.
    @Query(
            value =
                    """
                    select slot.id from slots slot where slot.lecturer_id=:lecturerId
                      and (exists(select 1 from bookings booking where booking.slot_id=slot.id)
                           or exists(select 1 from waitlist_entries entry where entry.slot_id=slot.id))
                    """,
            nativeQuery = true)
    List<UUID> findReferencedIds(@Param("lecturerId") UUID lecturerId);
}
