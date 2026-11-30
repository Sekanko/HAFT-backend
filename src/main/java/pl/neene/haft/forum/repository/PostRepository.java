package pl.neene.haft.forum.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.neene.haft.forum.model.Post;

import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID> {
}
