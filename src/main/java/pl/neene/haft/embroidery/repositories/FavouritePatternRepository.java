package pl.neene.haft.embroidery.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.embroidery.model.CrossStitchPattern;
import pl.neene.haft.embroidery.model.FavouritePattern;
import pl.neene.haft.embroidery.model.FavouritePatternId;
import pl.neene.haft.embroidery.model.PatternUserView;
import pl.neene.haft.interaction.model.TargetCountView;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static pl.neene.haft.embroidery.repositories.CrossStitchPatternRepository.READABLE_BY_VIEWER;

public interface FavouritePatternRepository extends JpaRepository<FavouritePattern, FavouritePatternId> {

    @Query("""
        SELECT fp.pattern.id
        FROM FavouritePattern fp
        WHERE fp.user.id = :userId AND fp.pattern.id IN :patternIds
    """)
    Set<UUID> findFavouriteIdsAmong(@Param("userId") UUID userId, @Param("patternIds") Collection<UUID> patternIds);

    @Query("""
        SELECT csp
        FROM FavouritePattern fp
        JOIN fp.pattern csp
        JOIN FETCH csp.creator c
        WHERE fp.user.id = :viewerId
          AND
    """ + READABLE_BY_VIEWER + """
        ORDER BY fp.createdAt DESC, csp.id
    """)
    Page<CrossStitchPattern> findReadableFavourites(@Param("viewerId") UUID viewerId, Pageable pageable);

    @Query("""
        SELECT other.user.id AS targetId, COUNT(other) AS count
        FROM FavouritePattern mine
        JOIN FavouritePattern other ON other.pattern = mine.pattern
        WHERE mine.user.id = :userId
          AND other.user.id <> :userId
        GROUP BY other.user.id
        ORDER BY COUNT(other) DESC
    """)
    List<TargetCountView> findSimilarUsers(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
        SELECT fp.pattern.id AS patternId, fp.user.id AS userId
        FROM FavouritePattern fp
        WHERE fp.user.id IN :userIds
          AND fp.createdAt >= :since
        ORDER BY fp.createdAt DESC
    """)
    List<PatternUserView> findByUsersSince(
            @Param("userIds") Collection<UUID> userIds,
            @Param("since") Instant since,
            Pageable pageable
    );

    @Query("""
        SELECT fp.pattern.creator.id AS targetId, COUNT(fp) AS count
        FROM FavouritePattern fp
        WHERE fp.user.id = :userId
          AND fp.pattern.creator.id <> :userId
        GROUP BY fp.pattern.creator.id
    """)
    List<TargetCountView> countUserFavouritesByCreator(@Param("userId") UUID userId);

    @Modifying
    @Query("DELETE FROM FavouritePattern fp WHERE fp.user.id = :userId")
    int deleteAllByUser(@Param("userId") UUID userId);
}
