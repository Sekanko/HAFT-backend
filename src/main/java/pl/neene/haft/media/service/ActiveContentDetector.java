package pl.neene.haft.media.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

public final class ActiveContentDetector {
    private static final Pattern ACTIVE_CONTENT = Pattern.compile(
            "<script|<iframe|<object|<embed|<html|<svg|<!doctype|javascript:");

    private ActiveContentDetector() {}

    public static boolean containsActiveContent(byte[] content) {
        String text = new String(content, StandardCharsets.ISO_8859_1).toLowerCase(Locale.ROOT);
        return ACTIVE_CONTENT.matcher(text).find();
    }
}
