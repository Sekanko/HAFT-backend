package pl.neene.haft.forum.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.neene.haft.forum.model.ForumGroup;

import java.util.UUID;

public interface ForumGroupRepository extends JpaRepository<ForumGroup, UUID> {
}
