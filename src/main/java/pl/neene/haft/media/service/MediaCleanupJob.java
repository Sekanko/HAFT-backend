package pl.neene.haft.media.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pl.neene.haft.common.services.S3Service;
import pl.neene.haft.media.model.Media;
import pl.neene.haft.media.repository.MediaRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class MediaCleanupJob {
    private static final Duration UNATTACHED_LIFETIME = Duration.ofHours(24);
    private static final int BATCH_SIZE = 100;

    private final MediaRepository mediaRepository;
    private final S3Service s3Service;

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT1H")
    public void removeUnattachedMedia() {
        Instant cutoff = Instant.now().minus(UNATTACHED_LIFETIME);
        int removed = 0;
        List<Media> batch;
        do {
            batch = mediaRepository.findByAttachedAtIsNullAndCreatedAtBeforeOrderByCreatedAt(
                    cutoff, PageRequest.of(0, BATCH_SIZE));
            batch.forEach(media -> s3Service.deleteObjectQuietly(media.getStorageKey()));
            mediaRepository.deleteAll(batch);
            removed += batch.size();
        } while (batch.size() == BATCH_SIZE);

        if (removed > 0) log.info("Removed {} unattached media", removed);
    }
}
