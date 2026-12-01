package pl.neene.haft.forum.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.neene.haft.forum.model.Post;

import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {
    @EntityGraph(attributePaths = "author")
    Optional<Post> findWithUserById(UUID id);

    long deleteByIdAndAuthor_id(UUID id, UUID authorId);
}
