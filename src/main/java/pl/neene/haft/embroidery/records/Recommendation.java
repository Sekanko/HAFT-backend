package pl.neene.haft.embroidery.records;

import pl.neene.haft.embroidery.enums.RecommendationReason;

import java.util.UUID;

public record Recommendation(UUID patternId, UUID creatorId, double score, RecommendationReason reason) {
}
