package pl.neene.haft.interaction.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.interaction.model.Reaction;
import pl.neene.haft.interaction.model.ReactionCountView;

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
}
