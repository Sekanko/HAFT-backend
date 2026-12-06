package pl.neene.haft.auth.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.auth.model.UserActionToken;
import pl.neene.haft.auth.model.UserActionTokenPurpose;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface UserActionTokenRepository extends JpaRepository<UserActionToken, UUID> {
    @Query("""
        SELECT t
        FROM UserActionToken t
        JOIN FETCH t.user
        WHERE t.tokenHash = :tokenHash
          AND t.purpose = :purpose
    """)
    Optional<UserActionToken> findByTokenHashAndPurpose(
            @Param("tokenHash") String tokenHash,
            @Param("purpose") UserActionTokenPurpose purpose
    );

    boolean existsByUser_IdAndPurposeAndCreatedAtAfter(UUID userId, UserActionTokenPurpose purpose, Instant after);

    @Modifying
    @Query("""
        DELETE FROM UserActionToken t
        WHERE t.user.id = :userId
          AND t.purpose = :purpose
          AND t.usedAt IS NULL
    """)
    int deleteUnused(@Param("userId") UUID userId, @Param("purpose") UserActionTokenPurpose purpose);

    @Modifying
    @Query("DELETE FROM UserActionToken t WHERE t.user.id = :userId")
    int deleteAllByUser(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM UserActionToken t WHERE t.expiresAt < :before")
    int deleteExpiredBefore(@Param("before") Instant before);
}
