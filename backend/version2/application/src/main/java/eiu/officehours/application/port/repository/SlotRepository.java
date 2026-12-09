package eiu.officehours.application.port.repository;

import eiu.officehours.domain.model.Slot;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface SlotRepository extends EntityStore<Slot, UUID> {

    java.util.Optional<Slot> findLockedById(UUID id);

    eiu.officehours.application.pagination.Slice<Slot> findDiscoveryCandidates(
            eiu.officehours.domain.enums.UserRole lecturerRole,
            Instant from,
            Instant to,
            UUID semesterId,
            UUID lecturerId,
            String department,
            String keyword,
            String status,
            boolean includeUnavailable,
            eiu.officehours.domain.enums.SlotStatus openStatus,
            Instant now,
            eiu.officehours.application.pagination.Pageable pageable);

    java.util.Optional<Slot> findDetailById(UUID id);

    List<Slot> findFutureForUpdate(UUID lecturerId, Instant now);

    List<UUID> findReferencedIds(UUID lecturerId);
}
