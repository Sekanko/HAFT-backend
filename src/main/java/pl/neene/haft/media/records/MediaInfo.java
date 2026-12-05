package pl.neene.haft.media.records;

import io.swagger.v3.oas.annotations.media.Schema;
import pl.neene.haft.media.enums.MediaKind;

import java.util.UUID;

public record MediaInfo(
        UUID id,
        @Schema(description = "Use it to choose between `<img>` and `<video>`")
        MediaKind kind,
        String contentType,
        long size,
        @Schema(description = "Temporary link (images 15 min, videos 2 h). Do not store it.")
        String url
) {}
