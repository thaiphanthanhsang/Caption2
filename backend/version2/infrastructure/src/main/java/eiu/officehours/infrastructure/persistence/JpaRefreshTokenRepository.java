package eiu.officehours.infrastructure.persistence;

import eiu.officehours.domain.model.RefreshToken;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Chỉ lưu hash của token; token gốc không được ghi xuống database. */
public interface JpaRefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {

    // Chỉ lấy id trước, service sẽ khóa user rồi mới đọc trạng thái token.
    @Query("select token.user.id from RefreshToken token where token.tokenHash = :hash")
    Optional<UUID> findOwnerByHash(@Param("hash") String hash);

    Optional<RefreshToken> findByTokenHash(String hash);

    // @Modifying dùng cho UPDATE/DELETE JPQL; service gọi trong @Transactional.
    @Modifying
    @Query(
            "update RefreshToken token set token.revokedAt = :now where token.user.id = :userId and"
                    + " token.revokedAt is null")
    int revokeAll(@Param("userId") UUID userId, @Param("now") Instant now);
}
