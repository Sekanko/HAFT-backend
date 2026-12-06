package pl.neene.haft.embroidery.services;

import pl.neene.haft.embroidery.enums.RecommendationReason;
import pl.neene.haft.embroidery.records.Recommendation;

import java.util.*;
import java.util.stream.Stream;

public final class RecommendationScorer {
    static final double SIMILAR_USERS_WEIGHT = 3;
    static final double FRIENDS_WEIGHT = 2;
    static final double CREATOR_WEIGHT = 1.5;
    static final double POPULARITY_WEIGHT = 0.2;
    static final int DIVERSITY_BLOCK = 10;
    static final int MAX_PER_CREATOR_IN_BLOCK = 2;

    private RecommendationScorer() {
    }

    public static List<Recommendation> rank(
            Map<UUID, UUID> creatorByPattern,
            Map<UUID, Double> similarUsersSupport,
            Map<UUID, Long> friendsActivity,
            Map<UUID, Long> creatorAffinity,
            Map<UUID, Long> popularity,
            List<UUID> fallbackIds,
            int limit
    ) {
        Map<UUID, Double> similarUsers = normalize(similarUsersSupport, creatorByPattern.keySet());
        Map<UUID, Double> friends = normalize(friendsActivity, creatorByPattern.keySet());
        Map<UUID, Double> creators = normalize(creatorAffinity, creatorByPattern.values());
        Map<UUID, Double> popular = normalize(popularity, creatorByPattern.keySet());

        List<Recommendation> scored = creatorByPattern.entrySet().stream()
                .map(entry -> score(entry.getKey(), entry.getValue(), similarUsers, friends, creators, popular))
                .filter(recommendation -> recommendation.score() > 0)
                .sorted(Comparator.comparingDouble(Recommendation::score).reversed()
                        .thenComparing(Recommendation::patternId))
                .toList();

        Set<UUID> scoredIds = new HashSet<>();
        scored.forEach(recommendation -> scoredIds.add(recommendation.patternId()));
        Stream<Recommendation> fallback = fallbackIds.stream()
                .distinct()
                .filter(id -> creatorByPattern.containsKey(id) && !scoredIds.contains(id))
                .map(id -> new Recommendation(id, creatorByPattern.get(id), 0, RecommendationReason.NEW));

        return diversify(Stream.concat(scored.stream(), fallback).toList(), limit);
    }

    private static Map<UUID, Double> normalize(Map<UUID, ? extends Number> values, Collection<UUID> keys) {
        double max = keys.stream()
                .map(values::get)
                .filter(Objects::nonNull)
                .mapToDouble(Number::doubleValue)
                .max()
                .orElse(0);
        if (max <= 0) return Map.of();

        double scale = Math.log1p(max);
        Map<UUID, Double> normalized = new HashMap<>();
        values.forEach((id, value) -> normalized.put(id, Math.log1p(Math.min(value.doubleValue(), max)) / scale));
        return normalized;
    }

    private static Recommendation score(
            UUID patternId,
            UUID creatorId,
            Map<UUID, Double> similarUsers,
            Map<UUID, Double> friends,
            Map<UUID, Double> creators,
            Map<UUID, Double> popular
    ) {
        Map<RecommendationReason, Double> components = new EnumMap<>(RecommendationReason.class);
        components.put(RecommendationReason.SIMILAR_USERS, SIMILAR_USERS_WEIGHT * similarUsers.getOrDefault(patternId, 0.0));
        components.put(RecommendationReason.FRIENDS, FRIENDS_WEIGHT * friends.getOrDefault(patternId, 0.0));
        components.put(RecommendationReason.CREATOR_YOU_LIKE, CREATOR_WEIGHT * creators.getOrDefault(creatorId, 0.0));
        components.put(RecommendationReason.POPULAR, POPULARITY_WEIGHT * popular.getOrDefault(patternId, 0.0));

        double total = components.values().stream().mapToDouble(Double::doubleValue).sum();
        RecommendationReason reason = components.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(RecommendationReason.POPULAR);
        return new Recommendation(patternId, creatorId, total, reason);
    }

    private static List<Recommendation> diversify(List<Recommendation> sorted, int limit) {
        List<Recommendation> remaining = new ArrayList<>(sorted);
        List<Recommendation> result = new ArrayList<>();
        Map<UUID, Integer> creatorsInBlock = new HashMap<>();

        while (!remaining.isEmpty() && result.size() < limit) {
            if (result.size() % DIVERSITY_BLOCK == 0) {
                creatorsInBlock.clear();
            }
            Recommendation next = remaining.remove(firstAllowedIndex(remaining, creatorsInBlock));
            creatorsInBlock.merge(next.creatorId(), 1, Integer::sum);
            result.add(next);
        }
        return result;
    }

    private static int firstAllowedIndex(List<Recommendation> remaining, Map<UUID, Integer> creatorsInBlock) {
        for (int i = 0; i < remaining.size(); i++) {
            if (creatorsInBlock.getOrDefault(remaining.get(i).creatorId(), 0) < MAX_PER_CREATOR_IN_BLOCK) {
                return i;
            }
        }
        return 0;
    }
}
