package pl.neene.haft.interaction.records;

import pl.neene.haft.interaction.enums.ReactionType;

import java.util.Map;

public record InteractionStats(
        Map<ReactionType, Long> reactions,
        ReactionType myReaction,
        long commentCount
) {
}
