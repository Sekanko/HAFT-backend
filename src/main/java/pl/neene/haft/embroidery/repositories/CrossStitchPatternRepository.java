package pl.neene.haft.embroidery.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.embroidery.model.CrossStitchPattern;
import pl.neene.haft.embroidery.model.PatternUserView;
import pl.neene.haft.interaction.model.TargetCountView;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CrossStitchPatternRepository extends JpaRepository<CrossStitchPattern, UUID> {
    String READABLE_BY_VIEWER = """
        (csp.visibility = Visibility.PUBLIC
         OR c.id = :viewerId
         OR (csp.visibility = Visibility.FRIENDS_ONLY AND EXISTS (
                SELECT 1 FROM Friendship f
                WHERE f.status = FriendshipStatus.ACCEPTED
                  AND ((f.sender.id = :viewerId AND f.receiver.id = c.id)
                    OR (f.receiver.id = :viewerId AND f.sender.id = c.id))
         )))
    """;

    String POPULARITY_SCORE = """
        (3 * (SELECT COUNT(fp) FROM FavouritePattern fp
              WHERE fp.pattern = csp AND fp.user <> csp.creator AND fp.createdAt >= :since)
         + 2 * (SELECT COUNT(cm) FROM Comment cm
                WHERE cm.pattern = csp AND cm.author <> csp.creator AND cm.createdAt >= :since)
         + (SELECT COUNT(r) FROM Reaction r
            WHERE r.pattern = csp AND r.user <> csp.creator AND r.createdAt >= :since))
    """;

    Optional<CrossStitchPattern> findByIdAndCreatorId(UUID id, UUID creatorId);

    @Query("""
        SELECT csp
        FROM CrossStitchPattern csp
        JOIN FETCH csp.creator c
        WHERE csp.id = :id
          AND
    """ + READABLE_BY_VIEWER)
    Optional<CrossStitchPattern> findReadableById(@Param("id") UUID id, @Param("viewerId") UUID viewerId);

    @Query("""
        SELECT csp 
        FROM CrossStitchPattern csp 
        JOIN FETCH csp.creator 
        WHERE csp.visibility = Visibility.PUBLIC 
    """)
    Page<CrossStitchPattern> findAllPublicPatterns(Pageable pageable);

    @Query("""
        SELECT csp
        FROM CrossStitchPattern csp
        JOIN FETCH csp.creator
        WHERE csp.creator.id = :creatorId
    """)
    Page<CrossStitchPattern> findByCreator_Id(
            @Param("creatorId") UUID creatorId,
            Pageable pageable
    );

    @Query("""
        SELECT csp
        FROM CrossStitchPattern csp
        JOIN FETCH csp.creator c
        WHERE c.id = :creatorId
          AND
    """ + READABLE_BY_VIEWER)
    Page<CrossStitchPattern> findReadableByCreatorId(
            @Param("creatorId") UUID creatorId,
            @Param("viewerId") UUID viewerId,
            Pageable pageable
    );

    @Query("""
        SELECT csp.id AS targetId,
    """ + POPULARITY_SCORE + """
            AS count
        FROM CrossStitchPattern csp
    """)
    List<TargetCountView> calculatePopularityScores(@Param("since") Instant since);

    @Query("""
        SELECT csp.id AS patternId, csp.creator.id AS userId
        FROM CrossStitchPattern csp
        WHERE csp.creator.id IN :creatorIds
        ORDER BY csp.createdAt DESC
    """)
    List<PatternUserView> findRecentByCreators(@Param("creatorIds") Collection<UUID> creatorIds, Pageable pageable);

    @Query("""
        SELECT csp.id AS patternId, csp.creator.id AS userId
        FROM CrossStitchPattern csp
        WHERE csp.visibility = Visibility.PUBLIC
        ORDER BY csp.createdAt DESC, csp.id
    """)
    List<PatternUserView> findRecentPublic(Pageable pageable);

    @Query("""
        SELECT csp.id AS patternId, c.id AS userId
        FROM CrossStitchPattern csp
        JOIN csp.creator c
        WHERE csp.id IN :ids
          AND c.id <> :viewerId
          AND
    """ + READABLE_BY_VIEWER)
    List<PatternUserView> findReadableForeignAmong(@Param("ids") Collection<UUID> ids, @Param("viewerId") UUID viewerId);

    @Query("""
        SELECT csp
        FROM CrossStitchPattern csp
        JOIN FETCH csp.creator
        WHERE csp.id IN :ids
    """)
    List<CrossStitchPattern> findAllWithCreatorByIdIn(@Param("ids") Collection<UUID> ids);

    @Query("SELECT csp.id FROM CrossStitchPattern csp WHERE csp.creator.id = :creatorId")
    List<UUID> findIdsByCreatorId(@Param("creatorId") UUID creatorId);
}
