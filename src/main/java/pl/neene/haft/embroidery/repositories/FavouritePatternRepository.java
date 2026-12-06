package pl.neene.haft.embroidery.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.embroidery.model.CrossStitchPattern;
import pl.neene.haft.embroidery.model.FavouritePattern;
import pl.neene.haft.embroidery.model.FavouritePatternId;

import java.util.Collection;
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
}
