package pl.neene.haft.embroidery.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.common.enums.Visibility;
import pl.neene.haft.common.exceptions.BadRequestException;
import pl.neene.haft.common.services.S3Service;
import pl.neene.haft.embroidery.exceptions.CrossStitchPatternNotFoundException;
import pl.neene.haft.embroidery.model.CrossStitchPattern;
import pl.neene.haft.embroidery.records.*;
import pl.neene.haft.embroidery.repositories.CrossStitchPatternRepository;
import pl.neene.haft.interaction.records.InteractionStats;
import pl.neene.haft.interaction.service.InteractionStatsService;
import pl.neene.haft.users.records.BasicUserInfo;
import pl.neene.haft.users.service.NeeNeUserService;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

@Slf4j
@Service
@RequiredArgsConstructor
public class CrossStitchPatternService {
    private final CrossStitchPatternRepository crossStitchPatternRepository;
    private final S3Service s3Service;
    private final NeeNeUserRepository userRepository;
    private final NeeNeUserService userService;
    private final InteractionStatsService statsService;

    @Transactional
    public CreatePatternResponse createPattern(CreatePatternRequest request, byte[] thumbnail, byte[] patternImg, UUID userId) {
        if (thumbnail == null || patternImg == null) throw new BadRequestException("Pattern and thumbnail files are required");

        String key = UUID.randomUUID().toString();
        String thumbnailKey = "thumbnails/" + key + ".json";
        String patternKey = "patterns/" + key + ".png";
        boolean isPublic = request.visibility().isPublic();

        NeeNeUser owner = userRepository.getReferenceById(userId);

        CrossStitchPattern newPattern = new CrossStitchPattern()
                .setCreator(owner)
                .setTitle(request.title())
                .setVisibility(request.visibility())
                .setCanvasDensity(request.canvasDensity())
                .setCanvasWidth(request.canvasWidth())
                .setCanvasHeight(request.canvasHeight())
                .setColorCount(request.colorCount())
                .setThumbnailKey(thumbnailKey)
                .setPatternKey(patternKey);

        UUID id = crossStitchPatternRepository.save(newPattern).getId();

        s3Service.store(thumbnail, thumbnailKey, isPublic);
        deleteIfRolledBack(thumbnailKey, isPublic);
        s3Service.store(patternImg, patternKey, isPublic);
        deleteIfRolledBack(patternKey, isPublic);

        log.info("Pattern created: {}", newPattern);
        return new CreatePatternResponse("Pattern saved successfully.", id);
    }

    public ChangePatternVisibilityResponse changePatternVisibility(UUID patternId, ChangePatternVisibilityRequest request, UUID userId){
        CrossStitchPattern pattern = getPatternOrThrow(patternId, userId);

        Visibility visibility = request.visibility();
        String visibilityStr = visibility.toString().toLowerCase(Locale.ROOT);

        if(pattern.getVisibility() == visibility){
            return new ChangePatternVisibilityResponse("Pattern is already " + visibilityStr);
        }
        callS3ServiceMethodTwice(s3Service::moveObject, pattern, s3Service::moveObject);
        pattern.setVisibility(visibility);

        crossStitchPatternRepository.save(pattern);

        log.info("Pattern visibility changed: {}", patternId);

        return new ChangePatternVisibilityResponse("Visibility changed to " + visibilityStr);
    }

    public DeletePatternResponse deletePattern(UUID patternId, UUID userId){
        CrossStitchPattern pattern = getPatternOrThrow(patternId, userId);

        callS3ServiceMethodTwice(s3Service::deleteObject, pattern);
        crossStitchPatternRepository.delete(pattern);

        return DeletePatternResponse.SUCCESS;
    }

    public CrossStitchPatternResponse getPattern(UUID patternId, UUID userId) {
        CrossStitchPattern pattern = getReadablePatternOrThrow(patternId, userId);
        ObjectS3Url urls = getObjectUrl(pattern);
        NeeNeUser creator = pattern.getCreator();
        log.info("Pattern retrieved: {}", patternId);
        return new CrossStitchPatternResponse(
                patternId,
                new BasicUserInfo(
                        creator.getId(),
                        creator.getFirstName(),
                        creator.getLastName(),
                        userService.getAvatarUrl(creator.getAvatarKey())
                ),
                pattern.getTitle(),
                pattern.getVisibility(),
                pattern.getCanvasHeight(),
                pattern.getCanvasWidth(),
                pattern.getCanvasDensity(),
                urls,
                statsService.forPattern(patternId, userId)
        );
    }

    public Page<BasicPatternInfo> getPattersPage(Pageable pageable, UUID userId) {
        Page<CrossStitchPattern> page = crossStitchPatternRepository.findAllPublicPatterns(pageable);
        return getBasicPatternInfos(userId, page);
    }

    public Page<BasicPatternInfo> getMyPattersPage(Pageable pageable, UUID userId) {
        Page<CrossStitchPattern> page = crossStitchPatternRepository.findByCreator_Id(userId, pageable);
        return getBasicPatternInfos(userId, page);
    }

    public Page<BasicPatternInfo> getUserPatterns(UUID authorId, Pageable pageable) {
        Page<CrossStitchPattern> page = crossStitchPatternRepository.findByCreator_IdAndVisibility_Public(authorId, pageable);
        return getBasicPatternInfos(authorId, page);
    }

    @NonNull
    private Page<BasicPatternInfo> getBasicPatternInfos(UUID userId, Page<CrossStitchPattern> page) {
        Map<UUID, InteractionStats> stats = statsService.forPatterns(
                page.getContent().stream().map(CrossStitchPattern::getId).toList(), userId);

        return page.map(entity -> {
                    NeeNeUser creator = entity.getCreator();
                    String fullName =  creator.getFirstName() + " " + creator.getLastName();

                    return new BasicPatternInfo(entity.getId(), entity.getTitle(), fullName, s3Service.generateUrl(entity.getPatternKey(), Visibility.PUBLIC.isPublic()), stats.get(entity.getId()));
                });
    }

    private void callS3ServiceMethodTwice(BiConsumer<String, Boolean> method, CrossStitchPattern pattern){
        callS3ServiceMethodTwice(method, pattern, s3Service::deleteObject);
    }

    private void callS3ServiceMethodTwice(BiConsumer<String, Boolean> method, CrossStitchPattern pattern, BiConsumer<String, Boolean> exceptionMethod){
        boolean isPublic = pattern.getVisibility().isPublic();
        String key1 = pattern.getThumbnailKey();
        String key2 = pattern.getPatternKey();

        try {
            method.accept(key1, isPublic);
            method.accept(key2, isPublic);
        } catch (Exception e) {
            exceptionMethod.accept(key1, !isPublic);
            log.error("Interaction with s3service went wrong!", e);
            throw new RuntimeException("S3 service is not available");
        }
    }

    private ObjectS3Url getObjectUrl(CrossStitchPattern pattern){
        boolean isPublic = pattern.getVisibility().isPublic();
        String thumbnailUrl = s3Service.generateUrl(pattern.getThumbnailKey(), isPublic);
        String patternUrl = s3Service.generateUrl(pattern.getPatternKey(), isPublic);

        return new ObjectS3Url(thumbnailUrl, patternUrl);
    }

    public CrossStitchPattern getReadablePatternOrThrow(UUID patternId, UUID userId){
        return crossStitchPatternRepository.findReadableById(patternId, userId).orElseThrow(() -> {
            log.warn("Pattern {} is not readable for user: {}", patternId, userId);
            return new CrossStitchPatternNotFoundException("Cannot find pattern with provided id");
        });
    }

    private void deleteIfRolledBack(String key, boolean isPublic) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) deleteQuietly(key, isPublic);
            }
        });
    }

    private void deleteQuietly(String key, boolean isPublic) {
        try {
            s3Service.deleteObject(key, isPublic);
        } catch (RuntimeException e) {
            log.warn("Failed to delete pattern file {} from S3", key, e);
        }
    }

    private CrossStitchPattern getPatternOrThrow(UUID patternId, UUID userId){
        return crossStitchPatternRepository.findByIdAndCreatorId(patternId, userId).orElseThrow(() -> {
            log.warn("Did not find pattern with id: {} for user: {}", patternId, userId);
            return new CrossStitchPatternNotFoundException("Cannot find pattern with provided id");
        });
    }

}
