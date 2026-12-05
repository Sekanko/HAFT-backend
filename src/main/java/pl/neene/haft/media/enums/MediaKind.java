package pl.neene.haft.media.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

import java.time.Duration;

@Getter
@RequiredArgsConstructor
public enum MediaKind {
    IMAGE(10L * 1024 * 1024, Duration.ofMinutes(15)),
    VIDEO(200L * 1024 * 1024, Duration.ofHours(2)),
    DATA(10L * 1024 * 1024, Duration.ofMinutes(15));

    private final long maxSizeBytes;
    private final Duration urlTtl;
}
