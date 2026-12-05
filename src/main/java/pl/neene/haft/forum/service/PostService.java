package pl.neene.haft.forum.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.common.exceptions.BadRequestException;
import pl.neene.haft.common.services.S3Service;
import pl.neene.haft.forum.exceptions.PostNotFoundException;
import pl.neene.haft.forum.model.ForumGroup;
import pl.neene.haft.forum.model.Post;
import pl.neene.haft.forum.model.PostView;
import pl.neene.haft.forum.records.post.*;
import pl.neene.haft.forum.repository.PostRepository;
import pl.neene.haft.interaction.records.InteractionStats;
import pl.neene.haft.interaction.service.InteractionStatsService;
import pl.neene.haft.users.records.BasicUserInfo;
import pl.neene.haft.users.service.NeeNeUserService;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostService {
    private static final String POST_NOT_FOUND = "Cannot find post with provided id";

    private final PostRepository postRepository;
    private final S3Service s3Service;
    private final NeeNeUserService userService;
    private final ForumGroupService groupService;
    private final InteractionStatsService statsService;

    @Transactional
    public CreatePostResponse createPost(UUID userId, ForumPostRequest request, byte[] image) {
        String content = contentOrNull(request);
        if (content == null && image == null) throw new BadRequestException("Post must contain text or image");

        ForumGroup group = groupService.getGroupForPosting(request == null ? null : request.groupId(), userId);
        String imgKey = image == null ? null : newPostImgKey();

        NeeNeUser user = userService.getReference(userId);
        Post post = new Post()
                .setAuthor(user)
                .setGroup(group)
                .setContent(content)
                .setImgKey(imgKey);

        UUID postId = postRepository.save(post).getId();

        if (imgKey != null) {
            s3Service.storeWithRollback(image, imgKey);
        }
        return new CreatePostResponse(postId);
    }

    @Transactional
    public EditPostResponse editPost(UUID userId, UUID postId, ForumPostRequest request, byte[] image) {
        String content = contentOrNull(request);
        if (content == null && image == null) throw new BadRequestException("Nothing to edit: provide text or image");

        Post post = postRepository.findById(postId)
                .filter(p -> p.getAuthor().getId().equals(userId))
                .orElseThrow(() -> new PostNotFoundException(POST_NOT_FOUND));

        if (content != null) post.setContent(content);
        post.setEditedAt(Instant.now());
        if (image != null) {
            String oldKey = post.getImgKey();
            String newKey = newPostImgKey();

            s3Service.storeWithRollback(image, newKey);
            s3Service.deleteAfterCommit(oldKey);

            post.setImgKey(newKey);
        }
        return new EditPostResponse(postId);
    }

    public Post getReadablePostOrThrow(UUID postId, UUID userId) {
        return postRepository.findVisibleById(postId, userId)
                .orElseThrow(() -> new PostNotFoundException(POST_NOT_FOUND));
    }

    public PostInfo getPostById(UUID userId, UUID postId) {
        Post post = getReadablePostOrThrow(postId, userId);

        return new PostInfo(
                post.getId(),
                userService.toBasicUserInfo(post.getAuthor(), userId),
                post.getGroup() == null ? null : new PostGroupInfo(post.getGroup().getId(), post.getGroup().getName()),
                post.getContent(),
                s3Service.generateUrl(post.getImgKey()),
                post.getCreatedAt(),
                post.getEditedAt(),
                statsService.forPost(post.getId(), userId)
        );
    }

    @Transactional
    public void deletePostById(UUID userId, UUID postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new PostNotFoundException(POST_NOT_FOUND));

        boolean isAllowed =
                post.getAuthor().getId().equals(userId)
                || (post.getGroup() != null && groupService.isModerator(post.getGroup().getId(), userId));
        if (!isAllowed) throw new PostNotFoundException(POST_NOT_FOUND);

        postRepository.delete(post);
        s3Service.deleteAfterCommit(post.getImgKey());
    }

    @Transactional
    public void deleteAllInGroup(UUID groupId) {
        List<String> imgKeys = postRepository.findImgKeysByGroup(groupId);
        postRepository.deleteAllByGroup(groupId);
        imgKeys.forEach(s3Service::deleteAfterCommit);
    }

    public PostSliceResponse getPosts(UUID userId, Pageable pageable) {
        return toSliceResponse(postRepository.findFeed(userId, pageable), userId);
    }

    public PostSliceResponse getMyPosts(UUID userId, Pageable pageable) {
        return toSliceResponse(postRepository.findMine(userId, pageable), userId);
    }

    public PostSliceResponse getGroupPosts(UUID userId, UUID groupId, Pageable pageable) {
        groupService.assertCanRead(groupId, userId);
        return toSliceResponse(postRepository.findByGroup(groupId, pageable), userId);
    }

    public PostSliceResponse getUserPosts(UUID userId, UUID authorId, Pageable pageable) {
        return toSliceResponse(postRepository.findByAuthor(authorId, userId, pageable), userId);
    }

    //helpers
    private static String contentOrNull(ForumPostRequest request) {
        String content = request == null ? null : request.content();
        return content == null || content.isBlank() ? null : content;
    }

    private static String newPostImgKey() {
        return "posts/" + UUID.randomUUID() + ".png";
    }

    // mappers
    private PostSliceResponse toSliceResponse(Slice<PostView> slice, UUID userId) {
        Map<UUID, InteractionStats> stats = statsService.forPosts(slice.stream().map(PostView::getId).toList(), userId);
        Function<NeeNeUser, BasicUserInfo> toUserInfo = userService.basicUserInfoMapper(userId);
        List<PostInfo> posts = slice.stream()
                .map(view -> postInfoFromView(view, stats.get(view.getId()), toUserInfo))
                .toList();
        return new PostSliceResponse(posts, slice.hasNext());
    }

    private PostInfo postInfoFromView(PostView view, InteractionStats stats, Function<NeeNeUser, BasicUserInfo> toUserInfo) {
        return new PostInfo(
                view.getId(),
                toUserInfo.apply(view.getAuthor()),
                view.getGroupId() == null ? null : new PostGroupInfo(view.getGroupId(), view.getGroupName()),
                view.getContent(),
                s3Service.generateUrl(view.getImgKey()),
                view.getCreatedAt(),
                view.getEditedAt(),
                stats
        );
    }
}
