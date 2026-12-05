package pl.neene.haft.media.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.neene.haft.media.records.InitiateUploadRequest;
import pl.neene.haft.media.records.MediaInfo;
import pl.neene.haft.media.records.UploadTicketResponse;
import pl.neene.haft.media.service.MediaService;

import java.util.UUID;

@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
@Tag(name = "Media", description = "File uploads. See \"How file uploads work\" at the top of this page.")
public class MediaController {
    private final MediaService mediaService;

    @PostMapping("/uploads")
    @Operation(
            summary = "Step 1: get an upload link",
            description = """
                    Declare what you want to upload. Returns `uploadUrl` and `headers`.
                    Then send the file with `PUT uploadUrl`, setting only the `Content-Type` header from `headers`
                    (no `Authorization` header). The link is valid for 10 minutes.
                    Errors: `Unsupported file type`, `File is too large`.
                    """
    )
    public ResponseEntity<UploadTicketResponse> initiateUpload(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody InitiateUploadRequest request
    ) {
        UploadTicketResponse ticket = mediaService.initiateUpload(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ticket);
    }

    @PostMapping("/{mediaId}/complete")
    @Operation(
            summary = "Step 2: confirm the upload",
            description = """
                    Call after the `PUT` finished. The server checks the file and returns its `MediaInfo`.
                    From now on the `mediaId` can be used in a form (avatar, post, message, pattern).
                    If the check fails the file is deleted and you can upload it again to the same link.
                    """
    )
    public ResponseEntity<MediaInfo> completeUpload(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID mediaId
    ) {
        MediaInfo media = mediaService.completeUpload(userId, mediaId);
        return ResponseEntity.status(HttpStatus.OK).body(media);
    }
}
