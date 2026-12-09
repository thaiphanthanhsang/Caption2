package eiu.officehours.application.port.repository;

import eiu.officehours.application.pagination.Page;
import eiu.officehours.application.pagination.Pageable;
import eiu.officehours.domain.enums.UserRole;
import eiu.officehours.domain.model.User;

import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends EntityStore<User, UUID> {

    Page<User> searchLecturers(
            UserRole role,
            String keyword,
            String department,
            boolean filterIds,
            java.util.List<UUID> ids,
            Pageable pageable);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<UUID> findIdByEmailIgnoreCase(String email);

    Optional<User> findLockedById(UUID id);

    long countByRoleAndIsActiveTrue(UserRole role);

    Optional<UserRole> findRoleById(UUID id);

    Page<User> searchUsers(
            String keyword, String role, String department, Boolean active, Pageable pageable);

    boolean hasRoleDependencies(UUID id);
}
