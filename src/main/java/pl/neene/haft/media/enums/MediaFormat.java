package pl.neene.haft.media.enums;

import lombok.Getter;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Predicate;

@Getter
public enum MediaFormat {
    JPEG("image/jpeg", "jpg", MediaKind.IMAGE,
            content -> hasBytesAt(content, 0, 0xFF, 0xD8, 0xFF)),
    PNG("image/png", "png", MediaKind.IMAGE,
            content -> hasBytesAt(content, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)),
    GIF("image/gif", "gif", MediaKind.IMAGE,
            content -> hasAsciiAt(content, 0, "GIF87a") || hasAsciiAt(content, 0, "GIF89a")),
    WEBP("image/webp", "webp", MediaKind.IMAGE,
            content -> hasAsciiAt(content, 0, "RIFF") && hasAsciiAt(content, 8, "WEBP")),
    MP4("video/mp4", "mp4", MediaKind.VIDEO,
            content -> hasAsciiAt(content, 4, "ftyp")),
    WEBM("video/webm", "webm", MediaKind.VIDEO,
            content -> hasBytesAt(content, 0, 0x1A, 0x45, 0xDF, 0xA3)),
    JSON("application/json", "json", MediaKind.DATA,
            MediaFormat::looksLikeJson);

    private final String contentType;
    private final String extension;
    private final MediaKind kind;
    private final Predicate<byte[]> signature;

    MediaFormat(String contentType, String extension, MediaKind kind, Predicate<byte[]> signature) {
        this.contentType = contentType;
        this.extension = extension;
        this.kind = kind;
        this.signature = signature;
    }

    public static Optional<MediaFormat> fromContentType(String contentType) {
        if (contentType == null) return Optional.empty();
        String normalized = contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(format -> format.contentType.equals(normalized))
                .findFirst();
    }

    public boolean matches(byte[] content) {
        return signature.test(content);
    }

    private static boolean hasBytesAt(byte[] content, int offset, int... expected) {
        if (content.length < offset + expected.length) return false;
        for (int i = 0; i < expected.length; i++) {
            if ((content[offset + i] & 0xFF) != expected[i]) return false;
        }
        return true;
    }

    private static boolean hasAsciiAt(byte[] content, int offset, String expected) {
        return hasBytesAt(content, offset, expected.chars().toArray());
    }

    private static boolean looksLikeJson(byte[] content) {
        String text = new String(content, StandardCharsets.UTF_8).stripLeading();
        return text.startsWith("{") || text.startsWith("[");
    }
}
