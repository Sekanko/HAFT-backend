package pl.neene.haft.embroidery.records;

import pl.neene.haft.embroidery.enums.RecommendationReason;

public record RecommendedPatternInfo(
        BasicPatternInfo pattern,
        RecommendationReason reason
) {
}
