package pl.neene.haft.media.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.neene.haft.media.model.Media;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MediaRepository extends JpaRepository<Media, UUID> {
    Optional<Media> findByIdAndOwner_Id(UUID id, UUID ownerId);

    List<Media> findByAttachedAtIsNullAndCreatedAtBeforeOrderByCreatedAt(Instant createdBefore, Pageable pageable);
}
