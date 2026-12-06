package pl.neene.haft.embroidery.records;

import java.util.UUID;

public record FavouritePatternResponse(UUID patternId, boolean isFavourite) {
}
