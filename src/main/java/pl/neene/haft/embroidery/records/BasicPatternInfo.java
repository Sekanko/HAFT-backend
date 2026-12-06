package pl.neene.haft.embroidery.records;

import pl.neene.haft.common.enums.Visibility;
import pl.neene.haft.interaction.records.InteractionStats;
import pl.neene.haft.users.records.BasicUserInfo;

import java.util.UUID;

public record BasicPatternInfo(
        UUID id,
        String title,
        BasicUserInfo owner,
        String url,
        InteractionStats interactions,
        Visibility visibility,
        boolean isFavourite
) {
}
