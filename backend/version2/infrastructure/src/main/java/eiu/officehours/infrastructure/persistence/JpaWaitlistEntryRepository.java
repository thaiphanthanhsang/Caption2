package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.enums.WaitlistStatus;
import eiu.officehours.domain.model.WaitlistEntry;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.*;

public interface JpaWaitlistEntryRepository extends JpaRepository<WaitlistEntry, UUID> {
    @Query(
            "select count(entry) from WaitlistEntry entry where entry.slot.id in :slotIds and"
                    + " (entry.status=:offered or (entry.status=:waiting and"
                    + " entry.student.isActive=true))")
    long countVisibleQueues(
            @Param("slotIds") List<UUID> slotIds,
            @Param("waiting") WaitlistStatus waiting,
            @Param("offered") WaitlistStatus offered);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query(
            """
            select entry from WaitlistEntry entry where entry.slot.id=:slotId and
             (entry.status=:offered or (entry.status=:waiting and exists
              (select account.id from User account where account.id=entry.student.id and account.isActive=true)))
            order by entry.requestedAt,entry.id
            """)
    List<WaitlistEntry> findDispatchQueueForUpdate(
            @Param("slotId") UUID slotId,
            @Param("waiting") WaitlistStatus waiting,
            @Param("offered") WaitlistStatus offered);

    @EntityGraph(attributePaths = {"slot", "slot.lecturer", "student"})
    @Query(
            """
            select entry from WaitlistEntry entry where entry.slot.id in :slotIds and
             (entry.status=:offered or (entry.status=:waiting and entry.student.isActive=true))
            order by entry.requestedAt,entry.id
            """)
    List<WaitlistEntry> findVisibleQueues(
            @Param("slotIds") List<UUID> slotIds,
            @Param("waiting") WaitlistStatus waiting,
            @Param("offered") WaitlistStatus offered);

    @Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("select entry from WaitlistEntry entry where entry.id=:id")
    Optional<WaitlistEntry> findLockedById(@Param("id") UUID id);

    Optional<WaitlistEntry> findBySlotIdAndStudentId(UUID slotId, UUID studentId);

    @EntityGraph(attributePaths = {"slot", "slot.lecturer"})
    List<WaitlistEntry> findByStudentIdOrderByRequestedAtDescIdAsc(UUID studentId);

    @Query(
            "select distinct entry.slot.id from WaitlistEntry entry where entry.slot.id in :slotIds"
                    + " and entry.status=:waiting and entry.student.isActive=true")
    List<UUID> findWaitingSlotIds(
            @Param("slotIds") List<UUID> slotIds, @Param("waiting") WaitlistStatus waiting);

    @Query(
            """
            select entry.slot.id from WaitlistEntry entry where entry.slot.id in :slotIds
              and entry.status=:offered and entry.offerExpiresAt>:now
            """)
    List<UUID> findHeldSlotIds(
            @Param("slotIds") List<UUID> slotIds,
            @Param("now") Instant now,
            @Param("offered") WaitlistStatus offered);

    // Một query group-count cho cả trang, không query từng slot và không trả tên sinh viên.
    @Query(
            """
            select entry.slot.id, count(entry) from WaitlistEntry entry
            where entry.slot.id in :slotIds and entry.student.isActive=true
              and (entry.status=:waiting or (entry.status=:offered and entry.offerExpiresAt>:now))
            group by entry.slot.id
            """)
    List<Object[]> countActiveBySlots(
            @Param("slotIds") List<UUID> slotIds,
            @Param("now") Instant now,
            @Param("waiting") WaitlistStatus waiting,
            @Param("offered") WaitlistStatus offered);
}
