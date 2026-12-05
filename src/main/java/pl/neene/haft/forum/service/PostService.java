package pl.neene.haft.forum.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.common.exceptions.BadRequestException;
import pl.neene.haft.forum.exceptions.PostNotFoundException;
import pl.neene.haft.forum.model.ForumGroup;
import pl.neene.haft.forum.model.Post;
import pl.neene.haft.forum.model.PostAttachmentView;
import pl.neene.haft.forum.model.PostView;
import pl.neene.haft.forum.records.post.*;
import pl.neene.haft.forum.repository.PostRepository;
import pl.neene.haft.interaction.records.InteractionStats;
import pl.neene.haft.interaction.service.InteractionStatsService;
import pl.neene.haft.media.enums.MediaPurpose;
import pl.neene.haft.media.model.Media;
import pl.neene.haft.media.records.MediaInfo;
import pl.neene.haft.media.service.MediaService;
import pl.neene.haft.users.records.BasicUserInfo;
import pl.neene.haft.users.service.NeeNeUserService;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostService {
    private static final String POST_NOT_FOUND = "Cannot find post with provided id";
    private static final String EMPTY_POST = "Post must contain text or attachment";

    private final PostRepository postRepository;
    private final MediaService mediaService;
    private final NeeNeUserService userService;
    private final ForumGroupService groupService;
    private final InteractionStatsService statsService;

    @Transactional
    public CreatePostResponse createPost(UUID userId, ForumPostRequest request) {
        String content = contentOrNull(request);
        List<UUID> mediaIds = request.mediaIds() == null ? List.of() : request.mediaIds();
        if (content == null && mediaIds.isEmpty()) throw new BadRequestException(EMPTY_POST);

        ForumGroup group = groupService.getGroupForPosting(request.groupId(), userId);

        NeeNeUser user = userService.getReference(userId);
        Post post = new Post()
                .setAuthor(user)
                .setGroup(group)
                .setContent(content)
                .setAttachments(mediaService.replaceAll(userId, List.of(), mediaIds, MediaPurpose.POST_ATTACHMENT));

        UUID postId = postRepository.save(post).getId();
        return new CreatePostResponse(postId);
    }

    @Transactional
    public EditPostResponse editPost(UUID userId, UUID postId, ForumPostRequest request) {
        String content = contentOrNull(request);
        if (content == null && request.mediaIds() == null) throw new BadRequestException("Nothing to edit: provide text or attachments");

        Post post = postRepository.findById(postId)
                .filter(p -> p.getAuthor().getId().equals(userId))
                .orElseThrow(() -> new PostNotFoundException(POST_NOT_FOUND));

        if (content != null) post.setContent(content);
        post.setEditedAt(Instant.now());
        if (request.mediaIds() != null) {
            List<Media> attachments = mediaService.replaceAll(
                    userId, post.getAttachments(), request.mediaIds(), MediaPurpose.POST_ATTACHMENT);
            post.getAttachments().clear();
            post.getAttachments().addAll(attachments);
        }
        if (post.getContent() == null && post.getAttachments().isEmpty()) throw new BadRequestException(EMPTY_POST);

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
                post.getAttachments().stream().map(mediaService::toInfo).toList(),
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

        List<Media> attachments = List.copyOf(post.getAttachments());
        postRepository.delete(post);
        attachments.forEach(mediaService::release);
    }

    @Transactional
    public void deleteAllInGroup(UUID groupId) {
        List<Media> attachments = postRepository.findAttachmentsByGroup(groupId);
        postRepository.deleteAttachmentLinksByGroup(groupId);
        postRepository.deleteAllByGroup(groupId);
        attachments.forEach(mediaService::release);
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
        String content = request.content();
        return content == null || content.isBlank() ? null : content;
    }

    private Map<UUID, List<MediaInfo>> attachmentsByPost(List<UUID> postIds) {
        if (postIds.isEmpty()) return Map.of();
        return postRepository.findAttachments(postIds).stream()
                .collect(Collectors.groupingBy(
                        PostAttachmentView::getPostId,
                        Collectors.mapping(view -> mediaService.toInfo(view.getMedia()), Collectors.toList())
                ));
    }

    // mappers
    private PostSliceResponse toSliceResponse(Slice<PostView> slice, UUID userId) {
        List<UUID> postIds = slice.stream().map(PostView::getId).toList();
        Map<UUID, InteractionStats> stats = statsService.forPosts(postIds, userId);
        Map<UUID, List<MediaInfo>> attachments = attachmentsByPost(postIds);
        Function<NeeNeUser, BasicUserInfo> toUserInfo = userService.basicUserInfoMapper(userId);
        List<PostInfo> posts = slice.stream()
                .map(view -> postInfoFromView(
                        view, attachments.getOrDefault(view.getId(), List.of()), stats.get(view.getId()), toUserInfo))
                .toList();
        return new PostSliceResponse(posts, slice.hasNext());
    }

    private PostInfo postInfoFromView(
            PostView view,
            List<MediaInfo> attachments,
            InteractionStats stats,
            Function<NeeNeUser, BasicUserInfo> toUserInfo
    ) {
        return new PostInfo(
                view.getId(),
                toUserInfo.apply(view.getAuthor()),
                view.getGroupId() == null ? null : new PostGroupInfo(view.getGroupId(), view.getGroupName()),
                view.getContent(),
                attachments,
                view.getCreatedAt(),
                view.getEditedAt(),
                stats
        );
    }
}
