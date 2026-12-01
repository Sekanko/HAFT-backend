package pl.neene.haft.forum.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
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
        String imgKey = image == null ? null : UUID.randomUUID().toString();

        NeeNeUser user = userService.getReference(userId);
        Post post = new Post()
                .setAuthor(user)
                .setGroup(group)
                .setContent(content)
                .setImgKey(imgKey);

        UUID postId = postRepository.save(post).getId();

        if (imgKey != null) {
            s3Service.store(image, getPostImgS3PathFromKey(imgKey), true);
            deleteImageIfRolledBack(imgKey);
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
            String newKey = UUID.randomUUID().toString();

            s3Service.store(image, getPostImgS3PathFromKey(newKey), true);
            deleteImageIfRolledBack(newKey);
            deleteImageAfterCommit(oldKey);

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
                userInfoFromAuthor(post.getAuthor()),
                post.getGroup() == null ? null : new PostGroupInfo(post.getGroup().getId(), post.getGroup().getName()),
                post.getContent(),
                getPostImgUrl(post.getImgKey()),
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
        deleteImageAfterCommit(post.getImgKey());
    }

    @Transactional
    public void deleteAllInGroup(UUID groupId) {
        List<String> imgKeys = postRepository.findImgKeysByGroup(groupId);
        postRepository.deleteAllByGroup(groupId);
        imgKeys.forEach(this::deleteImageAfterCommit);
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

    private void deleteImageIfRolledBack(String imgKey) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) deleteImageQuietly(imgKey);
            }
        });
    }

    private void deleteImageAfterCommit(String imgKey) {
        if (imgKey == null) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                deleteImageQuietly(imgKey);
            }
        });
    }

    private void deleteImageQuietly(String imgKey) {
        try {
            s3Service.deleteObject(getPostImgS3PathFromKey(imgKey), true);
        } catch (RuntimeException e) {
            log.warn("Failed to delete post image {} from S3", imgKey, e);
        }
    }

    private static String getPostImgS3PathFromKey(String imgKey) {
        return imgKey == null ? null : "posts/" + imgKey + ".png";
    }

    private String getPostImgUrl(String imgKey) {
        return imgKey == null ? null : s3Service.generateUrl(getPostImgS3PathFromKey(imgKey), true);
    }

    // mappers
    private PostSliceResponse toSliceResponse(Slice<PostView> slice, UUID userId) {
        Map<UUID, InteractionStats> stats = statsService.forPosts(slice.stream().map(PostView::getId).toList(), userId);
        List<PostInfo> posts = slice.stream().map(view -> postInfoFromView(view, stats.get(view.getId()))).toList();
        return new PostSliceResponse(posts, slice.hasNext());
    }

    private BasicUserInfo userInfoFromAuthor(NeeNeUser author) {
        return new BasicUserInfo(
                author.getId(),
                author.getFirstName(),
                author.getLastName(),
                userService.getAvatarUrl(author.getAvatarKey())
        );
    }

    private PostInfo postInfoFromView(PostView view, InteractionStats stats) {
        return new PostInfo(
                view.getId(),
                userInfoFromAuthor(view.getAuthor()),
                view.getGroupId() == null ? null : new PostGroupInfo(view.getGroupId(), view.getGroupName()),
                view.getContent(),
                getPostImgUrl(view.getImgKey()),
                view.getCreatedAt(),
                view.getEditedAt(),
                stats
        );
    }
}
