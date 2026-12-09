package eiu.officehours.application.port.repository;

import eiu.officehours.application.pagination.*;
import eiu.officehours.domain.model.ScheduleImport;

import java.util.List;
import java.util.UUID;

public interface ScheduleImportRepository extends EntityStore<ScheduleImport, UUID> {

    List<ScheduleImport> findOwnerHistory(UUID ownerId, UUID semesterId);

    Page<ScheduleImport> searchHistory(UUID ownerId, UUID semesterId, Pageable pageable);
}
