package pl.neene.haft.interaction.records;

import pl.neene.haft.interaction.enums.ReactionType;

import java.util.Map;

public record ReactionSummaryResponse(
        Map<ReactionType, Long> counts,
        ReactionType myReaction
) {
}
