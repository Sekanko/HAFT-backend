package pl.neene.haft.embroidery.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NonNull;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.common.enums.Visibility;
import pl.neene.haft.common.exceptions.ConflictException;
import pl.neene.haft.embroidery.enums.PopularityPeriod;
import pl.neene.haft.embroidery.exceptions.CrossStitchPatternNotFoundException;
import pl.neene.haft.embroidery.model.CrossStitchPattern;
import pl.neene.haft.embroidery.model.FavouritePattern;
import pl.neene.haft.embroidery.model.FavouritePatternId;
import pl.neene.haft.embroidery.records.*;
import pl.neene.haft.embroidery.repositories.CrossStitchPatternRepository;
import pl.neene.haft.embroidery.repositories.FavouritePatternRepository;
import pl.neene.haft.embroidery.repositories.PatternPopularityRepository;
import pl.neene.haft.interaction.records.InteractionStats;
import pl.neene.haft.interaction.service.InteractionStatsService;
import pl.neene.haft.media.enums.MediaPurpose;
import pl.neene.haft.media.service.MediaService;
import pl.neene.haft.users.records.BasicUserInfo;
import pl.neene.haft.users.service.NeeNeUserService;

import java.util.*;
import java.util.function.Function;

@Slf4j
@Service
@RequiredArgsConstructor
public class CrossStitchPatternService {
    private final CrossStitchPatternRepository crossStitchPatternRepository;
    private final MediaService mediaService;
    private final NeeNeUserRepository userRepository;
    private final NeeNeUserService userService;
    private final InteractionStatsService statsService;
    private final FavouritePatternRepository favouriteRepository;
    private final PatternPopularityRepository popularityRepository;

    @Transactional
    public CreatePatternResponse createPattern(CreatePatternRequest request, UUID userId) {
        NeeNeUser owner = userRepository.getReferenceById(userId);

        CrossStitchPattern newPattern = new CrossStitchPattern()
                .setCreator(owner)
                .setTitle(request.title())
                .setVisibility(request.visibility())
                .setCanvasDensity(request.canvasDensity())
                .setCanvasWidth(request.canvasWidth())
                .setCanvasHeight(request.canvasHeight())
                .setColorCount(request.colorCount())
                .setImage(mediaService.claim(userId, request.imageMediaId(), MediaPurpose.PATTERN_IMAGE))
                .setData(mediaService.claim(userId, request.dataMediaId(), MediaPurpose.PATTERN_DATA));

        UUID id = crossStitchPatternRepository.save(newPattern).getId();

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
        pattern.setVisibility(visibility);

        crossStitchPatternRepository.save(pattern);

        log.info("Pattern visibility changed: {}", patternId);

        return new ChangePatternVisibilityResponse("Visibility changed to " + visibilityStr);
    }

    @Transactional
    public DeletePatternResponse deletePattern(UUID patternId, UUID userId){
        CrossStitchPattern pattern = getPatternOrThrow(patternId, userId);

        crossStitchPatternRepository.delete(pattern);
        mediaService.release(pattern.getImage());
        mediaService.release(pattern.getData());

        return DeletePatternResponse.SUCCESS;
    }

    public CrossStitchPatternResponse getPattern(UUID patternId, UUID userId) {
        CrossStitchPattern pattern = getReadablePatternOrThrow(patternId, userId);
        ObjectS3Url urls = getObjectUrl(pattern);
        log.info("Pattern retrieved: {}", patternId);
        return new CrossStitchPatternResponse(
                patternId,
                userService.toBasicUserInfo(pattern.getCreator(), userId),
                pattern.getTitle(),
                pattern.getVisibility(),
                pattern.getCanvasHeight(),
                pattern.getCanvasWidth(),
                pattern.getCanvasDensity(),
                urls,
                statsService.forPattern(patternId, userId),
                userId != null && favouriteRepository.existsById(new FavouritePatternId(userId, patternId))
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

    public Page<BasicPatternInfo> getUserPatterns(UUID authorId, UUID viewerId, Pageable pageable) {
        Page<CrossStitchPattern> page = crossStitchPatternRepository.findReadableByCreatorId(authorId, viewerId, pageable);
        return getBasicPatternInfos(viewerId, page);
    }

    public Page<BasicPatternInfo> getPopularPatternsPage(PopularityPeriod period, Pageable pageable, UUID userId) {
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        Page<CrossStitchPattern> page = popularityRepository.findPopularPublicPatterns(period, unsorted);
        return getBasicPatternInfos(userId, page);
    }

    @Transactional
    public FavouritePatternResponse addToFavourites(UUID patternId, UUID userId) {
        CrossStitchPattern pattern = getReadablePatternOrThrow(patternId, userId);
        FavouritePatternId id = new FavouritePatternId(userId, patternId);
        if (favouriteRepository.existsById(id)) {
            return new FavouritePatternResponse(patternId, true);
        }

        FavouritePattern favourite = new FavouritePattern()
                .setId(id)
                .setUser(userRepository.getReferenceById(userId))
                .setPattern(pattern);
        try {
            favouriteRepository.saveAndFlush(favourite);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("Pattern is already being added to favourites, try again");
        }

        log.info("Pattern {} added to favourites of {}", patternId, userId);
        return new FavouritePatternResponse(patternId, true);
    }

    @Transactional
    public FavouritePatternResponse removeFromFavourites(UUID patternId, UUID userId) {
        favouriteRepository.findById(new FavouritePatternId(userId, patternId)).ifPresent(favourite -> {
            favouriteRepository.delete(favourite);
            log.info("Pattern {} removed from favourites of {}", patternId, userId);
        });
        return new FavouritePatternResponse(patternId, false);
    }

    public Page<BasicPatternInfo> getFavouritesPage(Pageable pageable, UUID userId) {
        Pageable unsorted = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        Page<CrossStitchPattern> page = favouriteRepository.findReadableFavourites(userId, unsorted);
        return getBasicPatternInfos(userId, page);
    }

    @NonNull
    private Page<BasicPatternInfo> getBasicPatternInfos(UUID viewerId, Page<CrossStitchPattern> page) {
        return new PageImpl<>(toBasicPatternInfos(page.getContent(), viewerId), page.getPageable(), page.getTotalElements());
    }

    public List<BasicPatternInfo> toBasicPatternInfos(List<CrossStitchPattern> patterns, UUID viewerId) {
        List<UUID> ids = patterns.stream().map(CrossStitchPattern::getId).toList();
        Map<UUID, InteractionStats> stats = statsService.forPatterns(ids, viewerId);
        Set<UUID> favourites = getFavouriteIds(viewerId, ids);

        Function<NeeNeUser, BasicUserInfo> toUserInfo = userService.basicUserInfoMapper(viewerId);

        return patterns.stream().map(entity -> new BasicPatternInfo(
                entity.getId(),
                entity.getTitle(),
                toUserInfo.apply(entity.getCreator()),
                mediaService.url(entity.getImage()),
                stats.get(entity.getId()),
                entity.getVisibility(),
                favourites.contains(entity.getId())
        )).toList();
    }

    private Set<UUID> getFavouriteIds(UUID viewerId, Collection<UUID> patternIds) {
        if (viewerId == null || patternIds.isEmpty()) return Set.of();
        return favouriteRepository.findFavouriteIdsAmong(viewerId, patternIds);
    }

    private ObjectS3Url getObjectUrl(CrossStitchPattern pattern){
        String thumbnailUrl = mediaService.url(pattern.getData());
        String patternUrl = mediaService.url(pattern.getImage());

        return new ObjectS3Url(thumbnailUrl, patternUrl);
    }

    public CrossStitchPattern getReadablePatternOrThrow(UUID patternId, UUID userId){
        return crossStitchPatternRepository.findReadableById(patternId, userId).orElseThrow(() -> {
            log.warn("Pattern {} is not readable for user: {}", patternId, userId);
            return new CrossStitchPatternNotFoundException("Cannot find pattern with provided id");
        });
    }

    private CrossStitchPattern getPatternOrThrow(UUID patternId, UUID userId){
        return crossStitchPatternRepository.findByIdAndCreatorId(patternId, userId).orElseThrow(() -> {
            log.warn("Did not find pattern with id: {} for user: {}", patternId, userId);
            return new CrossStitchPatternNotFoundException("Cannot find pattern with provided id");
        });
    }

}
