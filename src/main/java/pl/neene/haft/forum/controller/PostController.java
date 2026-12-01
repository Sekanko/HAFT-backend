package pl.neene.haft.forum.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pl.neene.haft.forum.records.post.*;
import pl.neene.haft.forum.service.PostService;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/posts")
public class PostController {
    private final PostService postService;

    @PostMapping(value = "/create", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CreatePostResponse> createPost(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestPart(value = "metadata", required = false) ForumPostRequest metadata,
            @RequestPart(value = "img", required = false) MultipartFile image
    ){
        CreatePostResponse response = postService.createPost(userId, metadata, toBytes(image));
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping(value = "/{postId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EditPostResponse> editPost(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID postId,
            @Valid @RequestPart(value = "metadata", required = false) ForumPostRequest metadata,
            @RequestPart(value = "img", required = false) MultipartFile image
    ){
        EditPostResponse response = postService.editPost(userId, postId, metadata, toBytes(image));
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<PostInfo> getPost(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID id
    ){
        PostInfo response = postService.getPostById(userId, id);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePost(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID id
    ){
        postService.deletePostById(userId, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<PostSliceResponse> getPostList(
            @AuthenticationPrincipal UUID userId,
            Pageable pageable
    ){
        PostSliceResponse posts = postService.getPosts(userId, pageable);
        return ResponseEntity.ok(posts);
    }

    @GetMapping("/me")
    public ResponseEntity<PostSliceResponse> getMyPosts(
            @AuthenticationPrincipal UUID userId,
            Pageable pageable
    ){
        PostSliceResponse posts = postService.getMyPosts(userId, pageable);
        return ResponseEntity.ok(posts);
    }

    @GetMapping("/group/{groupId}")
    public ResponseEntity<PostSliceResponse> getGroupPost(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID groupId,
            Pageable pageable
    ){
        PostSliceResponse posts = postService.getGroupPosts(userId, groupId, pageable);
        return ResponseEntity.ok(posts);
    }

    @GetMapping("/user/{authorId}")
    public ResponseEntity<PostSliceResponse> getUserPost(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID authorId,
            Pageable pageable
    ){
        PostSliceResponse posts = postService.getUserPosts(userId, authorId, pageable);
        return ResponseEntity.ok(posts);
    }

    private static byte[] toBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) return null;
        try {
            return file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
