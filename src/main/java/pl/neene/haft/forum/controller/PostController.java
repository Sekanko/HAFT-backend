package pl.neene.haft.forum.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import pl.neene.haft.forum.records.post.*;
import pl.neene.haft.forum.service.PostService;

import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/posts")
public class PostController {
    private final PostService postService;

    @PostMapping("/create")
    public ResponseEntity<CreatePostResponse> createPost(
            @AuthenticationPrincipal UUID userId,
            @Valid @RequestBody ForumPostRequest request
    ){
        CreatePostResponse response = postService.createPost(userId, request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PatchMapping("/{postId}")
    public ResponseEntity<EditPostResponse> editPost(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID postId,
            @Valid @RequestBody ForumPostRequest request
    ){
        EditPostResponse response = postService.editPost(userId, postId, request);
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
}
