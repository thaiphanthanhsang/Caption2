package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.Semester;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Spring Data tự sinh CRUD từ JpaRepository; thêm query khi triển khai service của phần này. */
public interface JpaSemesterRepository extends JpaRepository<Semester, UUID> {
    List<Semester>
            findByStartDateLessThanEqualAndEndDateGreaterThanEqualOrderByIsActiveDescStartDateDescIdAsc(
                    java.time.LocalDate start, java.time.LocalDate end);

    List<Semester> findAllByOrderByStartDateDescIdAsc();

    Optional<Semester> findByIsActiveTrue();

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update Semester semester set semester.isActive=false where semester.isActive=true")
    int deactivateAll();

    // Kiểm cả bảng có ON DELETE CASCADE để không âm thầm xóa lịch sử khi xóa semester.
    @Query(
            value =
                    """
                              select exists(select 1 from schedule_entries where semester_id=:id)
                                or exists(select 1 from schedule_imports where semester_id=:id)
                                or exists(select 1 from availability_rules where semester_id=:id)
                    or exists(select 1 from availability_exceptions exception
                              where exception.exception_date between
                                  (select start_date from semesters where id=:id)
                                  and (select end_date from semesters where id=:id))
                                or exists(select 1 from recurring_bookings where semester_id=:id)
                                or exists(select 1 from bookings where semester_id=:id)
                    """,
            nativeQuery = true)
    boolean hasDependencies(@Param("id") UUID id);
}
