package pl.neene.haft.media.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.common.services.S3Service;
import pl.neene.haft.common.services.S3Service.PresignedUpload;
import pl.neene.haft.common.services.S3Service.StoredObject;
import pl.neene.haft.media.enums.MediaFormat;
import pl.neene.haft.media.enums.MediaPurpose;
import pl.neene.haft.media.enums.MediaStatus;
import pl.neene.haft.media.exceptions.InvalidMediaException;
import pl.neene.haft.media.exceptions.MediaNotFoundException;
import pl.neene.haft.media.model.Media;
import pl.neene.haft.media.records.InitiateUploadRequest;
import pl.neene.haft.media.records.MediaInfo;
import pl.neene.haft.media.records.UploadTicketResponse;
import pl.neene.haft.media.repository.MediaRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MediaService {
    private static final Duration UPLOAD_URL_TTL = Duration.ofMinutes(10);
    private static final long INSPECTED_BYTES = 4096;

    private final MediaRepository mediaRepository;
    private final NeeNeUserRepository userRepository;
    private final S3Service s3Service;

    @Transactional
    public UploadTicketResponse initiateUpload(UUID ownerId, InitiateUploadRequest request) {
        MediaPurpose purpose = request.purpose();
        MediaFormat format = MediaFormat.fromContentType(request.contentType())
                .filter(purpose::allows)
                .orElseThrow(() -> new InvalidMediaException("Unsupported file type"));
        if (request.size() > format.getKind().getMaxSizeBytes()) {
            throw new InvalidMediaException("File is too large");
        }

        UUID mediaId = UUID.randomUUID();
        Media media = new Media()
                .setId(mediaId)
                .setOwner(userRepository.getReferenceById(ownerId))
                .setPurpose(purpose)
                .setFormat(format)
                .setStorageKey(purpose.getFolder() + "/" + mediaId + "." + format.getExtension())
                .setSizeBytes(request.size())
                .setStatus(MediaStatus.PENDING);
        mediaRepository.save(media);

        PresignedUpload upload = s3Service.presignUpload(
                media.getStorageKey(), format.getContentType(), request.size(), UPLOAD_URL_TTL);
        return new UploadTicketResponse(mediaId, upload.url(), "PUT", upload.headers(), upload.expiresAt());
    }

    @Transactional
    public MediaInfo completeUpload(UUID ownerId, UUID mediaId) {
        Media media = mediaRepository.findByIdAndOwner_Id(mediaId, ownerId)
                .orElseThrow(MediaNotFoundException::new);
        if (media.getStatus() == MediaStatus.READY) return toInfo(media);

        StoredObject stored = s3Service.head(media.getStorageKey())
                .orElseThrow(() -> new InvalidMediaException("File has not been uploaded"));
        try {
            verifyContent(media, stored);
        } catch (InvalidMediaException e) {
            s3Service.deleteObjectQuietly(media.getStorageKey());
            throw e;
        }

        media.setStatus(MediaStatus.READY);
        return toInfo(media);
    }

    @Transactional
    public Media claim(UUID ownerId, UUID mediaId, MediaPurpose purpose) {
        Media media = mediaRepository.findByIdAndOwner_Id(mediaId, ownerId)
                .orElseThrow(MediaNotFoundException::new);
        if (media.getStatus() != MediaStatus.READY || media.getPurpose() != purpose || media.getAttachedAt() != null) {
            throw new InvalidMediaException("Media cannot be used here");
        }
        return media.setAttachedAt(Instant.now());
    }

    @Transactional
    public Media replace(UUID ownerId, Media current, UUID replacementId, MediaPurpose purpose) {
        if (current != null && current.getId().equals(replacementId)) return current;

        Media replacement = claim(ownerId, replacementId, purpose);
        release(current);
        return replacement;
    }

    @Transactional
    public List<Media> replaceAll(UUID ownerId, List<Media> current, List<UUID> replacementIds, MediaPurpose purpose) {
        if (new HashSet<>(replacementIds).size() != replacementIds.size()) {
            throw new InvalidMediaException("The same media cannot be attached twice");
        }

        Map<UUID, Media> currentById = current.stream()
                .collect(Collectors.toMap(Media::getId, Function.identity()));
        List<Media> replacement = replacementIds.stream()
                .map(id -> currentById.containsKey(id) ? currentById.get(id) : claim(ownerId, id, purpose))
                .collect(Collectors.toCollection(ArrayList::new));

        current.stream()
                .filter(media -> !replacementIds.contains(media.getId()))
                .forEach(this::release);
        return replacement;
    }

    @Transactional
    public void release(Media media) {
        if (media == null) return;
        mediaRepository.delete(media);
        s3Service.deleteAfterCommit(media.getStorageKey());
    }

    public String url(Media media) {
        if (media == null) return null;
        return s3Service.generateUrl(media.getStorageKey(), media.getFormat().getKind().getUrlTtl());
    }

    public MediaInfo toInfo(Media media) {
        MediaFormat format = media.getFormat();
        return new MediaInfo(media.getId(), format.getKind(), format.getContentType(), media.getSizeBytes(), url(media));
    }

    private void verifyContent(Media media, StoredObject stored) {
        MediaFormat format = media.getFormat();
        if (stored.size() != media.getSizeBytes() || stored.size() > format.getKind().getMaxSizeBytes()) {
            throw new InvalidMediaException("File size does not match");
        }

        byte[] content = s3Service.readFirstBytes(media.getStorageKey(), Math.min(INSPECTED_BYTES, stored.size()));
        if (!format.matches(content)) {
            throw new InvalidMediaException("File content does not match its type");
        }
        if (ActiveContentDetector.containsActiveContent(content)) {
            throw new InvalidMediaException("File contains forbidden content");
        }
    }
}
