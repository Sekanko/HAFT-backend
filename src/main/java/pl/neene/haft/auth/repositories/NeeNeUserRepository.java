package pl.neene.haft.auth.repositories;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.auth.model.NeeNeUser;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NeeNeUserRepository extends JpaRepository<NeeNeUser, UUID> {
    boolean existsByEmail(String email);
    boolean existsByUsernameIgnoreCase(String username);
    Optional<NeeNeUser> findByEmail(String email);

    @Query(value = """
        SELECT u.*
        FROM neene_user u
        CROSS JOIN LATERAL (
            SELECT u.id = :viewerId OR (u.show_real_name AND (
                   u.profile_visibility = 'PUBLIC'
                OR (u.profile_visibility = 'FRIENDS_ONLY' AND EXISTS (
                        SELECT 1 FROM friendship f
                        WHERE f.status = 'ACCEPTED'
                          AND ((f.sender_id = :viewerId AND f.receiver_id = u.id)
                            OR (f.receiver_id = :viewerId AND f.sender_id = u.id))
                   ))
            )) AS names_visible
        ) v
        WHERE u.deleted_at IS NULL
          AND (lower(u.username) LIKE (lower(:q) || '%')
           OR lower(:q) <% lower(u.username)
           OR (v.names_visible AND (
                   lower(u.first_name) LIKE (lower(:q) || '%')
                OR lower(u.last_name)  LIKE (lower(:q) || '%')
                OR lower(:q) <% (lower(u.first_name) || ' ' || lower(u.last_name))
              )))
        ORDER BY
            (lower(u.username) = lower(:q)) DESC,
            greatest(
                word_similarity(lower(:q), lower(u.username)),
                CASE WHEN v.names_visible
                     THEN word_similarity(lower(:q), lower(u.first_name || ' ' || u.last_name))
                     ELSE 0 END
            ) DESC
        """, nativeQuery = true)
    Slice<NeeNeUser> search(@Param("q") String q, @Param("viewerId") UUID viewerId, Pageable pageable);

    boolean existsByIdAndDeletedAtIsNull(UUID id);

    @Query("""
        SELECT u.id
        FROM NeeNeUser u
        WHERE u.deletionScheduledAt <= :now
          AND u.deletedAt IS NULL
        ORDER BY u.deletionScheduledAt
    """)
    List<UUID> findIdsDueForDeletion(@Param("now") Instant now, Pageable pageable);
}
