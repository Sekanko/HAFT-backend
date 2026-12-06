package pl.neene.haft.interaction.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.interaction.model.Comment;
import pl.neene.haft.interaction.model.ReplyCountView;
import pl.neene.haft.interaction.model.TargetCountView;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public interface CommentRepository extends JpaRepository<Comment, UUID> {

    @Query("""
    SELECT c FROM Comment c
    JOIN FETCH c.author
    WHERE c.post.id = :postId
      AND c.parent IS NULL
    ORDER BY c.createdAt ASC, c.id ASC
    """)
    Slice<Comment> findFirstByPost(@Param("postId") UUID postId, Pageable pageable);

    @Query("""
    SELECT c FROM Comment c
    JOIN FETCH c.author
    WHERE c.post.id = :postId
      AND c.parent IS NULL
      AND (c.createdAt > :afterTime
           OR (c.createdAt = :afterTime AND c.id > :afterId))
    ORDER BY c.createdAt ASC, c.id ASC
    """)
    Slice<Comment> findAfterByPost(@Param("postId") UUID postId,
                                   @Param("afterTime") Instant afterTime,
                                   @Param("afterId") UUID afterId,
                                   Pageable pageable);

    @Query("""
    SELECT c FROM Comment c
    JOIN FETCH c.author
    WHERE c.pattern.id = :patternId
      AND c.parent IS NULL
    ORDER BY c.createdAt ASC, c.id ASC
    """)
    Slice<Comment> findFirstByPattern(@Param("patternId") UUID patternId, Pageable pageable);

    @Query("""
    SELECT c FROM Comment c
    JOIN FETCH c.author
    WHERE c.pattern.id = :patternId
      AND c.parent IS NULL
      AND (c.createdAt > :afterTime
           OR (c.createdAt = :afterTime AND c.id > :afterId))
    ORDER BY c.createdAt ASC, c.id ASC
    """)
    Slice<Comment> findAfterByPattern(@Param("patternId") UUID patternId,
                                      @Param("afterTime") Instant afterTime,
                                      @Param("afterId") UUID afterId,
                                      Pageable pageable);

    @Query("""
    SELECT c FROM Comment c
    JOIN FETCH c.author
    WHERE c.parent.id = :parentId
    ORDER BY c.createdAt ASC, c.id ASC
    """)
    Slice<Comment> findFirstReplies(@Param("parentId") UUID parentId, Pageable pageable);

    @Query("""
    SELECT c FROM Comment c
    JOIN FETCH c.author
    WHERE c.parent.id = :parentId
      AND (c.createdAt > :afterTime
           OR (c.createdAt = :afterTime AND c.id > :afterId))
    ORDER BY c.createdAt ASC, c.id ASC
    """)
    Slice<Comment> findAfterReplies(@Param("parentId") UUID parentId,
                                    @Param("afterTime") Instant afterTime,
                                    @Param("afterId") UUID afterId,
                                    Pageable pageable);

    @Query("""
    SELECT c.parent.id AS parentId, COUNT(c) AS count
    FROM Comment c
    WHERE c.parent.id IN :parentIds
    GROUP BY c.parent.id
    """)
    List<ReplyCountView> countReplies(@Param("parentIds") Collection<UUID> parentIds);

    @Query("""
    SELECT c.post.id AS targetId, COUNT(c) AS count
    FROM Comment c
    WHERE c.post.id IN :postIds
    GROUP BY c.post.id
    """)
    List<TargetCountView> countByPosts(@Param("postIds") Collection<UUID> postIds);

    @Query("""
    SELECT c.pattern.id AS targetId, COUNT(c) AS count
    FROM Comment c
    WHERE c.pattern.id IN :patternIds
    GROUP BY c.pattern.id
    """)
    List<TargetCountView> countByPatterns(@Param("patternIds") Collection<UUID> patternIds);

    @Query("""
        SELECT c.pattern.creator.id AS targetId, COUNT(c) AS count
        FROM Comment c
        WHERE c.author.id = :userId
          AND c.pattern.creator.id <> :userId
        GROUP BY c.pattern.creator.id
    """)
    List<TargetCountView> countUserPatternCommentsByCreator(@Param("userId") UUID userId);

    @Query("""
        SELECT DISTINCT c.pattern.id
        FROM Comment c
        WHERE c.author.id = :userId
          AND c.pattern.id IN :patternIds
    """)
    Set<UUID> findCommentedPatternIdsAmong(@Param("userId") UUID userId, @Param("patternIds") Collection<UUID> patternIds);
}
