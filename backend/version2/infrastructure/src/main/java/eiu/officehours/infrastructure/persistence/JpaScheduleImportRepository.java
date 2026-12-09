package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.ScheduleImport;

import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

/** Spring Data tự sinh CRUD từ JpaRepository; thêm query khi triển khai service của phần này. */
public interface JpaScheduleImportRepository extends JpaRepository<ScheduleImport, UUID> {
    @Query(
            """
            select batch from ScheduleImport batch
            where batch.semester.id=:semesterId
              and coalesce(batch.targetUser.id, batch.uploadedBy.id)=:ownerId
            order by batch.createdAt desc, batch.id
            """)
    List<ScheduleImport> findOwnerHistory(
            @Param("ownerId") UUID ownerId, @Param("semesterId") UUID semesterId);

    @Query(
            """
            select batch from ScheduleImport batch
            where (:semesterId is null or batch.semester.id=:semesterId)
              and (:ownerId is null or coalesce(batch.targetUser.id, batch.uploadedBy.id)=:ownerId)
            """)
    Page<ScheduleImport> searchHistory(
            @Param("ownerId") UUID ownerId,
            @Param("semesterId") UUID semesterId,
            Pageable pageable);
}
