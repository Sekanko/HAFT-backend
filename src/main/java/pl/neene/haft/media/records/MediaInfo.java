package pl.neene.haft.media.records;

import pl.neene.haft.media.enums.MediaKind;

import java.util.UUID;

public record MediaInfo(
        UUID id,
        MediaKind kind,
        String contentType,
        long size,
        String url
) {}
