package pl.neene.haft.interaction.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.neene.haft.interaction.records.CommentInfo;
import pl.neene.haft.interaction.records.CommentRequest;
import pl.neene.haft.interaction.records.CommentSliceResponse;
import pl.neene.haft.interaction.service.CommentService;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class CommentController {
    private final CommentService commentService;

    @PostMapping("/posts/{postId}/comments")
    public ResponseEntity<CommentInfo> addToPost(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID postId,
            @Valid @RequestBody CommentRequest request
    ){
        CommentInfo response = commentService.addToPost(userId, postId, request.content());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/posts/{postId}/comments")
    public ResponseEntity<CommentSliceResponse> getPostComments(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID postId,
            @RequestParam(required = false) Instant afterTime,
            @RequestParam(required = false) UUID afterId,
            @RequestParam(defaultValue = "20") int size
    ){
        return ResponseEntity.ok(commentService.getPostComments(userId, postId, afterTime, afterId, size));
    }

    @PostMapping("/patterns/{patternId}/comments")
    public ResponseEntity<CommentInfo> addToPattern(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID patternId,
            @Valid @RequestBody CommentRequest request
    ){
        CommentInfo response = commentService.addToPattern(userId, patternId, request.content());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/patterns/{patternId}/comments")
    public ResponseEntity<CommentSliceResponse> getPatternComments(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID patternId,
            @RequestParam(required = false) Instant afterTime,
            @RequestParam(required = false) UUID afterId,
            @RequestParam(defaultValue = "20") int size
    ){
        return ResponseEntity.ok(commentService.getPatternComments(userId, patternId, afterTime, afterId, size));
    }

    @PostMapping("/comments/{commentId}/replies")
    public ResponseEntity<CommentInfo> addReply(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID commentId,
            @Valid @RequestBody CommentRequest request
    ){
        CommentInfo response = commentService.addReply(userId, commentId, request.content());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/comments/{commentId}/replies")
    public ResponseEntity<CommentSliceResponse> getReplies(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID commentId,
            @RequestParam(required = false) Instant afterTime,
            @RequestParam(required = false) UUID afterId,
            @RequestParam(defaultValue = "20") int size
    ){
        return ResponseEntity.ok(commentService.getReplies(userId, commentId, afterTime, afterId, size));
    }

    @PatchMapping("/comments/{commentId}")
    public ResponseEntity<CommentInfo> editComment(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID commentId,
            @Valid @RequestBody CommentRequest request
    ){
        return ResponseEntity.ok(commentService.editComment(userId, commentId, request.content()));
    }

    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<Void> deleteComment(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID commentId
    ){
        commentService.deleteComment(userId, commentId);
        return ResponseEntity.noContent().build();
    }
}
