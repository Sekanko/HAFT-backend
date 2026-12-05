package pl.neene.haft.media.records;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record UploadTicketResponse(
        UUID mediaId,
        String uploadUrl,
        String method,
        Map<String, String> headers,
        Instant expiresAt
) {}
