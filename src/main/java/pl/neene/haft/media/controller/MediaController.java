package pl.neene.haft.media.controller;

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
public class MediaController {
    private final MediaService mediaService;

    @PostMapping("/uploads")
    public ResponseEntity<UploadTicketResponse> initiateUpload(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody InitiateUploadRequest request
    ) {
        UploadTicketResponse ticket = mediaService.initiateUpload(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(ticket);
    }

    @PostMapping("/{mediaId}/complete")
    public ResponseEntity<MediaInfo> completeUpload(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID mediaId
    ) {
        MediaInfo media = mediaService.completeUpload(userId, mediaId);
        return ResponseEntity.status(HttpStatus.OK).body(media);
    }
}
