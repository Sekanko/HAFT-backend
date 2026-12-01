package pl.neene.haft.forum.controller;

import jakarta.websocket.server.PathParam;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import pl.neene.haft.forum.records.*;
import pl.neene.haft.forum.service.PostService;

import java.util.List;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/posts")
public class PostController {
    private final PostService postService;

    @PostMapping("/create")
    public ResponseEntity<CreatePostResponse> createPost(
            @AuthenticationPrincipal UUID userId,
            @RequestParam("metadata") ForumPostRequest metadata,
            @RequestParam("img") MultipartFile image
    ){
        try {
            byte[] bytes = image.getBytes();
            CreatePostResponse response = postService.createPost(userId, metadata, bytes);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (Exception e){
            throw new IllegalArgumentException();
        }
    }
    @PatchMapping("/{postId}")
    public ResponseEntity<EditPostResponse> editPost(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID postId,
            @RequestParam("metadata") ForumPostRequest metadata,
            @RequestParam("img") MultipartFile image
    ){
        try {
            byte[] bytes = image.getBytes();
            EditPostResponse response = postService.editPost(userId, postId, metadata, bytes);
            return ResponseEntity.ok(response);
        } catch (Exception e){
            throw new IllegalArgumentException();
        }
    }



    @GetMapping("/{id}")
    public ResponseEntity<PostInfo> getPost(@PathVariable UUID id){
        PostInfo response = postService.getPostById(id);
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
