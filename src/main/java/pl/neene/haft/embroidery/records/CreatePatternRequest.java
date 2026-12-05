package pl.neene.haft.embroidery.records;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import pl.neene.haft.common.enums.Visibility;

import java.util.UUID;

public record CreatePatternRequest(
        String title,
        Visibility visibility,
        int canvasDensity,
        int canvasWidth,
        int canvasHeight,
        int colorCount,
        @Schema(description = "Id of an uploaded file with purpose `PATTERN_IMAGE` (the picture)")
        @NotNull UUID imageMediaId,
        @Schema(description = "Id of an uploaded file with purpose `PATTERN_DATA` (the JSON with pattern data)")
        @NotNull UUID dataMediaId
) {
}
