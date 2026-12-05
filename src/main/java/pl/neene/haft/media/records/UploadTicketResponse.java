package pl.neene.haft.media.records;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record UploadTicketResponse(
        @Schema(description = "Id of the file, send it to `/complete` and later in a form")
        UUID mediaId,
        @Schema(description = "Send the file here with `PUT`")
        String uploadUrl,
        @Schema(example = "PUT")
        String method,
        @Schema(description = "Headers for the `PUT`. Set `content-type`, the browser sets `content-length` itself.")
        Map<String, String> headers,
        @Schema(description = "The upload must start before this time")
        Instant expiresAt
) {}
