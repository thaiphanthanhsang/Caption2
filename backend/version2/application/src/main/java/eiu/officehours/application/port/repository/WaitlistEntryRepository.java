package eiu.officehours.application.port.repository;

import eiu.officehours.domain.enums.WaitlistStatus;
import eiu.officehours.domain.model.WaitlistEntry;

import java.time.Instant;
import java.util.*;

public interface WaitlistEntryRepository extends EntityStore<WaitlistEntry, UUID> {

    long countVisibleQueues(List<UUID> slotIds, WaitlistStatus waiting, WaitlistStatus offered);

    List<WaitlistEntry> findDispatchQueueForUpdate(
            UUID slotId, WaitlistStatus waiting, WaitlistStatus offered);

    List<WaitlistEntry> findVisibleQueues(
            List<UUID> slotIds, WaitlistStatus waiting, WaitlistStatus offered);

    Optional<WaitlistEntry> findLockedById(UUID id);

    Optional<WaitlistEntry> findBySlotIdAndStudentId(UUID slotId, UUID studentId);

    List<WaitlistEntry> findByStudentIdOrderByRequestedAtDescIdAsc(UUID studentId);

    List<UUID> findWaitingSlotIds(List<UUID> slotIds, WaitlistStatus waiting);

    List<UUID> findHeldSlotIds(List<UUID> slotIds, Instant now, WaitlistStatus offered);

    List<Object[]> countActiveBySlots(
            List<UUID> slotIds, Instant now, WaitlistStatus waiting, WaitlistStatus offered);
}
