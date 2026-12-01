package pl.neene.haft.forum.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.neene.haft.forum.model.ForumGroup;

import java.util.UUID;

public interface ForumGroupRepository extends JpaRepository<ForumGroup, UUID> {

    @Query("""
    SELECT g FROM ForumGroup g
    WHERE LOWER(g.name) LIKE LOWER(CONCAT('%', :query, '%'))
    ORDER BY g.createdAt DESC, g.id DESC
    """)
    Slice<ForumGroup> search(@Param("query") String query, Pageable pageable);
}
