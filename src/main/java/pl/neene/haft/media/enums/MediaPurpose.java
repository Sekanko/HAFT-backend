package pl.neene.haft.media.enums;

import lombok.Getter;

import java.util.Set;

import static pl.neene.haft.media.enums.MediaFormat.*;

@Getter
public enum MediaPurpose {
    AVATAR("avatars", Set.of(JPEG, PNG, GIF, WEBP)),
    GROUP_AVATAR("group-avatars", Set.of(JPEG, PNG, GIF, WEBP)),
    POST_ATTACHMENT("posts", Set.of(JPEG, PNG, GIF, WEBP, MP4, WEBM)),
    CHAT_ATTACHMENT("chat", Set.of(JPEG, PNG, GIF, WEBP, MP4, WEBM)),
    PATTERN_IMAGE("patterns", Set.of(JPEG, PNG, WEBP)),
    PATTERN_DATA("pattern-data", Set.of(JSON));

    private final String folder;
    private final Set<MediaFormat> allowedFormats;

    MediaPurpose(String folder, Set<MediaFormat> allowedFormats) {
        this.folder = folder;
        this.allowedFormats = allowedFormats;
    }

    public boolean allows(MediaFormat format) {
        return allowedFormats.contains(format);
    }
}
