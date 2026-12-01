package pl.neene.haft.interaction.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.neene.haft.interaction.records.ReactionRequest;
import pl.neene.haft.interaction.records.ReactionSummaryResponse;
import pl.neene.haft.interaction.service.ReactionService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class ReactionController {
    private final ReactionService reactionService;

    @PutMapping("/posts/{postId}/reaction")
    public ResponseEntity<ReactionSummaryResponse> reactToPost(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID postId,
            @Valid @RequestBody ReactionRequest request
    ){
        return ResponseEntity.ok(reactionService.reactToPost(userId, postId, request.type()));
    }

    @DeleteMapping("/posts/{postId}/reaction")
    public ResponseEntity<ReactionSummaryResponse> removePostReaction(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID postId
    ){
        return ResponseEntity.ok(reactionService.removePostReaction(userId, postId));
    }

    @PutMapping("/patterns/{patternId}/reaction")
    public ResponseEntity<ReactionSummaryResponse> reactToPattern(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID patternId,
            @Valid @RequestBody ReactionRequest request
    ){
        return ResponseEntity.ok(reactionService.reactToPattern(userId, patternId, request.type()));
    }

    @DeleteMapping("/patterns/{patternId}/reaction")
    public ResponseEntity<ReactionSummaryResponse> removePatternReaction(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID patternId
    ){
        return ResponseEntity.ok(reactionService.removePatternReaction(userId, patternId));
    }
}
