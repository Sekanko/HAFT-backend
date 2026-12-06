package pl.neene.haft.embroidery.services;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import pl.neene.haft.embroidery.enums.PopularityPeriod;
import pl.neene.haft.embroidery.model.CrossStitchPattern;
import pl.neene.haft.embroidery.model.PatternUserView;
import pl.neene.haft.embroidery.records.BasicPatternInfo;
import pl.neene.haft.embroidery.records.Recommendation;
import pl.neene.haft.embroidery.records.RecommendedPatternInfo;
import pl.neene.haft.embroidery.repositories.CrossStitchPatternRepository;
import pl.neene.haft.embroidery.repositories.FavouritePatternRepository;
import pl.neene.haft.embroidery.repositories.PatternPopularityRepository;
import pl.neene.haft.interaction.model.TargetCountView;
import pl.neene.haft.interaction.model.TargetReactionView;
import pl.neene.haft.interaction.repository.CommentRepository;
import pl.neene.haft.interaction.repository.ReactionRepository;
import pl.neene.haft.users.repositories.FriendshipRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

@Service
@RequiredArgsConstructor
public class PatternRecommendationService {
    private static final int SIMILAR_USERS_LIMIT = 50;
    private static final int SIMILAR_USERS_FAVOURITES_LIMIT = 500;
    private static final Duration SIMILAR_USERS_WINDOW = Duration.ofDays(90);
    private static final int FRIENDS_ACTIVITY_LIMIT = 500;
    private static final Duration FRIENDS_WINDOW = Duration.ofDays(30);
    private static final int TOP_CREATORS_LIMIT = 10;
    private static final int CREATOR_PATTERNS_LIMIT = 200;
    private static final int POPULAR_LIMIT = 50;
    private static final PopularityPeriod POPULARITY_PERIOD = PopularityPeriod.WEEK;
    private static final int POOL_SIZE = 100;
    private static final int NEWEST_LIMIT = POOL_SIZE;

    private final CrossStitchPatternRepository patternRepository;
    private final FavouritePatternRepository favouriteRepository;
    private final PatternPopularityRepository popularityRepository;
    private final ReactionRepository reactionRepository;
    private final CommentRepository commentRepository;
    private final FriendshipRepository friendshipRepository;
    private final CrossStitchPatternService patternService;

    public Page<RecommendedPatternInfo> getForYouPage(Pageable pageable, UUID userId) {
        Instant now = Instant.now();
        Map<UUID, Double> similarUsersSupport = getSimilarUsersSupport(userId, now);
        Map<UUID, Long> friendsActivity = getFriendsActivity(userId, now);
        Map<UUID, Long> creatorAffinity = getCreatorAffinity(userId);
        Set<UUID> creatorPatternIds = getTopCreatorsPatternIds(creatorAffinity);
        Map<UUID, Long> popularity = getPopularity();
        List<UUID> newestIds = getNewestPublicIds();

        Set<UUID> candidateIds = new HashSet<>();
        candidateIds.addAll(similarUsersSupport.keySet());
        candidateIds.addAll(friendsActivity.keySet());
        candidateIds.addAll(creatorPatternIds);
        candidateIds.addAll(popularity.keySet());
        candidateIds.addAll(newestIds);

        List<Recommendation> ranked = RecommendationScorer.rank(
                getEligibleCandidates(userId, candidateIds),
                similarUsersSupport,
                friendsActivity,
                creatorAffinity,
                popularity,
                newestIds,
                POOL_SIZE
        );
        return toPage(ranked, pageable, userId);
    }

    private Map<UUID, Double> getSimilarUsersSupport(UUID userId, Instant now) {
        Map<UUID, Long> similarity = toCountMap(
                favouriteRepository.findSimilarUsers(userId, PageRequest.of(0, SIMILAR_USERS_LIMIT)));
        if (similarity.isEmpty()) return Map.of();

        Map<UUID, Double> support = new HashMap<>();
        favouriteRepository.findByUsersSince(
                similarity.keySet(),
                now.minus(SIMILAR_USERS_WINDOW),
                PageRequest.of(0, SIMILAR_USERS_FAVOURITES_LIMIT)
        ).forEach(row -> support.merge(row.getPatternId(), (double) similarity.get(row.getUserId()), Double::sum));
        return support;
    }

    private Map<UUID, Long> getFriendsActivity(UUID userId, Instant now) {
        List<UUID> friendIds = friendshipRepository.findFriendIds(userId);
        if (friendIds.isEmpty()) return Map.of();

        Instant since = now.minus(FRIENDS_WINDOW);
        PageRequest limit = PageRequest.of(0, FRIENDS_ACTIVITY_LIMIT);
        Map<UUID, Set<UUID>> friendsByPattern = new HashMap<>();
        Stream.concat(
                favouriteRepository.findByUsersSince(friendIds, since, limit).stream(),
                reactionRepository.findPatternReactionsByUsersSince(friendIds, since, limit).stream()
        ).forEach(row -> friendsByPattern
                .computeIfAbsent(row.getPatternId(), id -> new HashSet<>())
                .add(row.getUserId()));

        return friendsByPattern.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, entry -> (long) entry.getValue().size()));
    }

    private Map<UUID, Long> getCreatorAffinity(UUID userId) {
        Map<UUID, Long> affinity = new HashMap<>();
        Stream.of(
                favouriteRepository.countUserFavouritesByCreator(userId),
                reactionRepository.countUserPatternReactionsByCreator(userId),
                commentRepository.countUserPatternCommentsByCreator(userId)
        ).flatMap(List::stream).forEach(row -> affinity.merge(row.getTargetId(), row.getCount(), Long::sum));
        return affinity;
    }

    private Set<UUID> getTopCreatorsPatternIds(Map<UUID, Long> creatorAffinity) {
        List<UUID> topCreators = creatorAffinity.entrySet().stream()
                .sorted(Map.Entry.<UUID, Long>comparingByValue().reversed())
                .limit(TOP_CREATORS_LIMIT)
                .map(Map.Entry::getKey)
                .toList();
        if (topCreators.isEmpty()) return Set.of();

        return patternRepository.findRecentByCreators(topCreators, PageRequest.of(0, CREATOR_PATTERNS_LIMIT))
                .stream()
                .map(PatternUserView::getPatternId)
                .collect(Collectors.toSet());
    }

    private Map<UUID, Long> getPopularity() {
        return toCountMap(popularityRepository.findPopularPublicScores(
                POPULARITY_PERIOD, PageRequest.of(0, POPULAR_LIMIT)));
    }

    private List<UUID> getNewestPublicIds() {
        return patternRepository.findRecentPublic(PageRequest.of(0, NEWEST_LIMIT)).stream()
                .map(PatternUserView::getPatternId)
                .toList();
    }

    private Map<UUID, UUID> getEligibleCandidates(UUID userId, Set<UUID> candidateIds) {
        if (candidateIds.isEmpty()) return Map.of();

        Map<UUID, UUID> creatorByPattern = new HashMap<>();
        patternRepository.findReadableForeignAmong(candidateIds, userId)
                .forEach(row -> creatorByPattern.put(row.getPatternId(), row.getUserId()));
        if (creatorByPattern.isEmpty()) return creatorByPattern;

        Set<UUID> readableIds = creatorByPattern.keySet();
        Set<UUID> seen = new HashSet<>(favouriteRepository.findFavouriteIdsAmong(userId, readableIds));
        reactionRepository.findUserReactionsOnPatterns(userId, readableIds).stream()
                .map(TargetReactionView::getTargetId)
                .forEach(seen::add);
        seen.addAll(commentRepository.findCommentedPatternIdsAmong(userId, readableIds));

        readableIds.removeAll(seen);
        return creatorByPattern;
    }

    private Page<RecommendedPatternInfo> toPage(List<Recommendation> ranked, Pageable pageable, UUID userId) {
        PageRequest pageRequest = PageRequest.of(pageable.getPageNumber(), pageable.getPageSize());
        int from = (int) Math.min(pageRequest.getOffset(), ranked.size());
        int to = Math.min(from + pageRequest.getPageSize(), ranked.size());
        List<Recommendation> slice = ranked.subList(from, to);
        if (slice.isEmpty()) return new PageImpl<>(List.of(), pageRequest, ranked.size());

        Map<UUID, CrossStitchPattern> patternsById = patternRepository
                .findAllWithCreatorByIdIn(slice.stream().map(Recommendation::patternId).toList())
                .stream()
                .collect(Collectors.toMap(CrossStitchPattern::getId, Function.identity()));
        List<Recommendation> found = slice.stream()
                .filter(recommendation -> patternsById.containsKey(recommendation.patternId()))
                .toList();
        List<BasicPatternInfo> infos = patternService.toBasicPatternInfos(
                found.stream().map(recommendation -> patternsById.get(recommendation.patternId())).toList(),
                userId
        );

        List<RecommendedPatternInfo> content = IntStream.range(0, found.size())
                .mapToObj(i -> new RecommendedPatternInfo(infos.get(i), found.get(i).reason()))
                .toList();
        return new PageImpl<>(content, pageRequest, ranked.size());
    }

    private static Map<UUID, Long> toCountMap(List<TargetCountView> rows) {
        return rows.stream().collect(Collectors.toMap(TargetCountView::getTargetId, TargetCountView::getCount));
    }
}
