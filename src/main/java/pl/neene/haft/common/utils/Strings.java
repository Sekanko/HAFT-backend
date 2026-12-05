package pl.neene.haft.common.utils;

public final class Strings {
    private Strings() {
    }

    public static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
