package pl.neene.haft.interaction.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.neene.haft.interaction.enums.ReactionType;
import pl.neene.haft.interaction.model.TargetCountView;
import pl.neene.haft.interaction.model.TargetReactionCountView;
import pl.neene.haft.interaction.model.TargetReactionView;
import pl.neene.haft.interaction.records.InteractionStats;
import pl.neene.haft.interaction.repository.CommentRepository;
import pl.neene.haft.interaction.repository.ReactionRepository;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InteractionStatsService {
    private final ReactionRepository reactionRepository;
    private final CommentRepository commentRepository;

    public Map<UUID, InteractionStats> forPosts(Collection<UUID> postIds, UUID userId) {
        if (postIds.isEmpty()) return Map.of();
        return build(
                postIds,
                reactionRepository.countByPosts(postIds),
                userId == null ? List.of() : reactionRepository.findUserReactionsOnPosts(userId, postIds),
                commentRepository.countByPosts(postIds)
        );
    }

    public Map<UUID, InteractionStats> forPatterns(Collection<UUID> patternIds, UUID userId) {
        if (patternIds.isEmpty()) return Map.of();
        return build(
                patternIds,
                reactionRepository.countByPatterns(patternIds),
                userId == null ? List.of() : reactionRepository.findUserReactionsOnPatterns(userId, patternIds),
                commentRepository.countByPatterns(patternIds)
        );
    }

    public InteractionStats forPost(UUID postId, UUID userId) {
        return forPosts(List.of(postId), userId).get(postId);
    }

    public InteractionStats forPattern(UUID patternId, UUID userId) {
        return forPatterns(List.of(patternId), userId).get(patternId);
    }

    private static Map<UUID, InteractionStats> build(
            Collection<UUID> ids,
            List<TargetReactionCountView> reactionCounts,
            List<TargetReactionView> myReactions,
            List<TargetCountView> commentCounts
    ) {
        Map<UUID, Map<ReactionType, Long>> reactions = new HashMap<>();
        for (UUID id : ids) reactions.put(id, emptyReactionMap());
        reactionCounts.forEach(row -> reactions.get(row.getTargetId()).put(row.getType(), row.getCount()));

        Map<UUID, ReactionType> mine = myReactions.stream()
                .collect(Collectors.toMap(TargetReactionView::getTargetId, TargetReactionView::getType));
        Map<UUID, Long> comments = commentCounts.stream()
                .collect(Collectors.toMap(TargetCountView::getTargetId, TargetCountView::getCount));

        Map<UUID, InteractionStats> result = new HashMap<>();
        for (UUID id : ids) {
            result.put(id, new InteractionStats(reactions.get(id), mine.get(id), comments.getOrDefault(id, 0L)));
        }
        return result;
    }

    private static Map<ReactionType, Long> emptyReactionMap() {
        Map<ReactionType, Long> map = new EnumMap<>(ReactionType.class);
        for (ReactionType type : ReactionType.values()) map.put(type, 0L);
        return map;
    }
}
