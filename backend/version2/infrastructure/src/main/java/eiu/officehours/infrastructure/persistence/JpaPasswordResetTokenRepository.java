package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.PasswordResetToken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Chỉ lưu hash của token; token gốc không được ghi xuống database. */
public interface JpaPasswordResetTokenRepository extends JpaRepository<PasswordResetToken, UUID> {

    // Chỉ lấy id trước, service sẽ khóa user rồi mới đọc trạng thái token.
    @Query("select token.user.id from PasswordResetToken token where token.tokenHash = :hash")
    Optional<UUID> findOwnerByHash(@Param("hash") String hash);

    Optional<PasswordResetToken> findByTokenHash(String hash);

    // @Modifying dùng cho UPDATE/DELETE JPQL; service gọi trong @Transactional.
    @Modifying
    @Query(
            "update PasswordResetToken token set token.usedAt = :now where token.user.id = :userId"
                    + " and token.usedAt is null")
    int invalidateAll(@Param("userId") UUID userId, @Param("now") Instant now);
}
