package pl.neene.haft.embroidery.records;

import pl.neene.haft.common.enums.Visibility;
import pl.neene.haft.interaction.records.InteractionStats;
import pl.neene.haft.users.records.BasicUserInfo;

import java.util.UUID;

public record CrossStitchPatternResponse(
        UUID id,
        BasicUserInfo creator,
        String title,
        Visibility visibility,
        int canvasHeight,
        int canvasWidth,
        int canvasDensity,
        ObjectS3Url objectS3Url,
        InteractionStats interactions,
        boolean isFavourite
) {
}
