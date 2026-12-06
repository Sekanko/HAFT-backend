package pl.neene.haft.interaction.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.embroidery.model.PatternUserView;
import pl.neene.haft.interaction.model.Reaction;
import pl.neene.haft.interaction.model.ReactionCountView;
import pl.neene.haft.interaction.model.TargetCountView;
import pl.neene.haft.interaction.model.TargetReactionCountView;
import pl.neene.haft.interaction.model.TargetReactionView;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ReactionRepository extends JpaRepository<Reaction, UUID> {
    Optional<Reaction> findByUser_IdAndPost_Id(UUID userId, UUID postId);

    Optional<Reaction> findByUser_IdAndPattern_Id(UUID userId, UUID patternId);

    @Query("""
        SELECT r.type AS type, COUNT(r) AS count
        FROM Reaction r
        WHERE r.post.id = :postId
        GROUP BY r.type
    """)
    List<ReactionCountView> countByPost(@Param("postId") UUID postId);

    @Query("""
        SELECT r.type AS type, COUNT(r) AS count
        FROM Reaction r
        WHERE r.pattern.id = :patternId
        GROUP BY r.type
    """)
    List<ReactionCountView> countByPattern(@Param("patternId") UUID patternId);

    @Query("""
        SELECT r.post.id AS targetId, r.type AS type, COUNT(r) AS count
        FROM Reaction r
        WHERE r.post.id IN :postIds
        GROUP BY r.post.id, r.type
    """)
    List<TargetReactionCountView> countByPosts(@Param("postIds") Collection<UUID> postIds);

    @Query("""
        SELECT r.pattern.id AS targetId, r.type AS type, COUNT(r) AS count
        FROM Reaction r
        WHERE r.pattern.id IN :patternIds
        GROUP BY r.pattern.id, r.type
    """)
    List<TargetReactionCountView> countByPatterns(@Param("patternIds") Collection<UUID> patternIds);

    @Query("""
        SELECT r.post.id AS targetId, r.type AS type
        FROM Reaction r
        WHERE r.user.id = :userId AND r.post.id IN :postIds
    """)
    List<TargetReactionView> findUserReactionsOnPosts(@Param("userId") UUID userId, @Param("postIds") Collection<UUID> postIds);

    @Query("""
        SELECT r.pattern.id AS targetId, r.type AS type
        FROM Reaction r
        WHERE r.user.id = :userId AND r.pattern.id IN :patternIds
    """)
    List<TargetReactionView> findUserReactionsOnPatterns(@Param("userId") UUID userId, @Param("patternIds") Collection<UUID> patternIds);

    @Query("""
        SELECT r.pattern.id AS patternId, r.user.id AS userId
        FROM Reaction r
        WHERE r.user.id IN :userIds
          AND r.pattern IS NOT NULL
          AND r.createdAt >= :since
        ORDER BY r.createdAt DESC
    """)
    List<PatternUserView> findPatternReactionsByUsersSince(
            @Param("userIds") Collection<UUID> userIds,
            @Param("since") Instant since,
            Pageable pageable
    );

    @Query("""
        SELECT r.pattern.creator.id AS targetId, COUNT(r) AS count
        FROM Reaction r
        WHERE r.user.id = :userId
          AND r.pattern.creator.id <> :userId
        GROUP BY r.pattern.creator.id
    """)
    List<TargetCountView> countUserPatternReactionsByCreator(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM Reaction r WHERE r.user.id = :userId")
    int deleteAllByUser(@Param("userId") UUID userId);
}
