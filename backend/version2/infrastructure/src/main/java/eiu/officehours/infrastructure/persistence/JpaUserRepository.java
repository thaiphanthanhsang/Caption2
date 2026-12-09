package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.model.User;

import jakarta.persistence.LockModeType;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

/** Truy vấn user; việc kiểm quyền và cập nhật dữ liệu đặt trong UserService. */
public interface JpaUserRepository extends JpaRepository<User, UUID> {
    @Query(
            """
            select user from User user where user.role=:role and user.isActive=true
              and (:keyword is null or lower(user.fullName) like :keyword escape '\\'
                   or lower(user.department) like :keyword escape '\\')
              and (:department is null or user.department=:department)
              and (:filterIds=false or user.id in :ids)
            """)
    Page<User> searchLecturers(
            @Param("role") UserRole role,
            @Param("keyword") String keyword,
            @Param("department") String department,
            @Param("filterIds") boolean filterIds,
            @Param("ids") java.util.List<UUID> ids,
            Pageable pageable);

    @Query("select user from User user where lower(user.email) = lower(:email)")
    Optional<User> findByEmailIgnoreCase(@Param("email") String email);

    @Query("select user.id from User user where lower(user.email) = lower(:email)")
    Optional<UUID> findIdByEmailIgnoreCase(@Param("email") String email);

    // CẦN GIỮ: SELECT FOR UPDATE khóa một user đến khi transaction kết thúc.
    // Hai request refresh/reset cùng user phải chờ nhau, tránh dùng token hai lần.
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select user from User user where user.id = :id")
    Optional<User> findLockedById(@Param("id") UUID id);

    long countByRoleAndIsActiveTrue(UserRole role);

    @Query("select user.role from User user where user.id=:id")
    Optional<UserRole> findRoleById(@Param("id") UUID id);

    // JPQL gần với SQL quen thuộc: truyền null nghĩa là bỏ qua bộ lọc đó.
    // keyword đã có % và đã escape ký tự đặc biệt trước khi truyền vào đây.
    @Query(
            """
            select user from User user
            where (:keyword is null or lower(user.fullName) like :keyword escape '\\'
                   or lower(user.email) like :keyword escape '\\')
              and (:role is null or cast(user.role as string) = :role)
              and (:department is null or user.department = :department)
              and (:active is null or user.isActive = :active)
            """)
    Page<User> searchUsers(
            @Param("keyword") String keyword,
            @Param("role") String role,
            @Param("department") String department,
            @Param("active") Boolean active,
            Pageable pageable);

    // CẦN GIỮ: đổi role có thể làm dữ liệu lịch cũ không còn đúng vai trò.
    // Đây là SQL cố định, id vẫn được bind bằng @Param, không ghép chuỗi từ client.
    @Query(
            value =
                    """
                              select exists(select 1 from slots where lecturer_id=:id)
                    or exists(select 1 from schedule_entries where user_id=:id)
                    or exists(select 1 from schedule_imports where coalesce(target_user_id, uploaded_by)=:id)
                                or exists(select 1 from availability_rules where lecturer_id=:id)
                                or exists(select 1 from availability_exceptions where lecturer_id=:id)
                                or exists(select 1 from bookings where student_id=:id or lecturer_id=:id)
                                or exists(select 1 from booking_participants where student_id=:id)
                                or exists(select 1 from waitlist_entries where student_id=:id)
                                or exists(select 1 from recurring_bookings where student_id=:id or lecturer_id=:id)
                    """,
            nativeQuery = true)
    boolean hasRoleDependencies(@Param("id") UUID id);
}
