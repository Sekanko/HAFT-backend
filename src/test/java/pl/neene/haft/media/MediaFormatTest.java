package pl.neene.haft.media;

import org.junit.jupiter.api.Test;
import pl.neene.haft.media.enums.MediaFormat;
import pl.neene.haft.media.enums.MediaPurpose;
import pl.neene.haft.media.service.ActiveContentDetector;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class MediaFormatTest {
    private static byte[] bytes(int... values) {
        byte[] result = new byte[values.length];
        for (int i = 0; i < values.length; i++) result[i] = (byte) values[i];
        return result;
    }

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void fromContentType_ignoresCaseAndParameters() {
        assertEquals(Optional.of(MediaFormat.JSON), MediaFormat.fromContentType("Application/JSON; charset=utf-8"));
        assertEquals(Optional.empty(), MediaFormat.fromContentType("application/pdf"));
        assertEquals(Optional.empty(), MediaFormat.fromContentType(null));
    }

    @Test
    void rasterAndVideoSignatures_areRecognized() {
        assertTrue(MediaFormat.JPEG.matches(bytes(0xFF, 0xD8, 0xFF, 0xE0)));
        assertTrue(MediaFormat.PNG.matches(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)));
        assertTrue(MediaFormat.GIF.matches(ascii("GIF89a")));
        assertTrue(MediaFormat.WEBP.matches(ascii("RIFF\0\0\0\0WEBP")));
        assertTrue(MediaFormat.MP4.matches(ascii("\0\0\0\u0018ftypmp42")));
        assertTrue(MediaFormat.WEBM.matches(bytes(0x1A, 0x45, 0xDF, 0xA3)));
    }

    @Test
    void mismatchedOrTruncatedContent_isRejected() {
        assertFalse(MediaFormat.PNG.matches(bytes(0xFF, 0xD8, 0xFF, 0xE0)));
        assertFalse(MediaFormat.JPEG.matches(bytes(0xFF, 0xD8)));
        assertFalse(MediaFormat.WEBP.matches(ascii("RIFF\0\0\0\0WAVE")));
    }

    @Test
    void svg_isNotSupported() {
        assertEquals(Optional.empty(), MediaFormat.fromContentType("image/svg+xml"));
    }

    @Test
    void activeContent_isDetectedInAnyFormat() {
        assertTrue(ActiveContentDetector.containsActiveContent(ascii("GIF89a/*<SCRIPT>alert(1)</script>*/")));
        assertTrue(ActiveContentDetector.containsActiveContent(ascii("{\"url\":\"JavaScript:alert(1)\"}")));
        assertTrue(ActiveContentDetector.containsActiveContent(ascii("\0\0<!DOCTYPE html><html>")));
        assertFalse(ActiveContentDetector.containsActiveContent(bytes(0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)));
        assertFalse(ActiveContentDetector.containsActiveContent(ascii("{\"width\":10,\"cells\":[1,2,3]}")));
    }

    @Test
    void json_mustStartWithObjectOrArray() {
        assertTrue(MediaFormat.JSON.matches(ascii("  \n{\"a\":1}")));
        assertTrue(MediaFormat.JSON.matches(ascii("[1]")));
        assertFalse(MediaFormat.JSON.matches(ascii("<svg/>")));
    }

    @Test
    void purposes_restrictFormats() {
        assertTrue(MediaPurpose.AVATAR.allows(MediaFormat.GIF));
        assertFalse(MediaPurpose.AVATAR.allows(MediaFormat.MP4));
        assertTrue(MediaPurpose.POST_ATTACHMENT.allows(MediaFormat.WEBM));
        assertFalse(MediaPurpose.PATTERN_IMAGE.allows(MediaFormat.GIF));
        assertTrue(MediaPurpose.PATTERN_DATA.allows(MediaFormat.JSON));
    }
}
