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
    Optional<CrossStitchPattern> findByIdAndCreatorId(UUID id, UUID creatorId);

    @Query("""
        SELECT csp
        FROM CrossStitchPattern csp
        JOIN FETCH csp.creator c
        WHERE csp.id = :id
          AND (csp.visibility = Visibility.PUBLIC OR c.id = :userId)
    """)
    Optional<CrossStitchPattern> findReadableById(@Param("id") UUID id, @Param("userId") UUID userId);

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
    JOIN FETCH csp.creator
    WHERE csp.creator.id = :creatorId
    AND csp.visibility = Visibility.PUBLIC
    """)
    Page<CrossStitchPattern> findByCreator_IdAndVisibility_Public(
            @Param("creatorId") UUID creatorId,
            Pageable pageable
    );
}
