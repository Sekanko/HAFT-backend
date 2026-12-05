package pl.neene.haft.embroidery.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.embroidery.model.CrossStitchPattern;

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
}
