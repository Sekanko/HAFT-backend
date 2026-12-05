package pl.neene.haft.interaction.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.common.exceptions.BadRequestException;
import pl.neene.haft.embroidery.model.CrossStitchPattern;
import pl.neene.haft.embroidery.services.CrossStitchPatternService;
import pl.neene.haft.forum.model.Post;
import pl.neene.haft.forum.service.ForumGroupService;
import pl.neene.haft.forum.service.PostService;
import pl.neene.haft.interaction.exceptions.CommentNotFoundException;
import pl.neene.haft.interaction.model.Comment;
import pl.neene.haft.interaction.model.ReplyCountView;
import pl.neene.haft.interaction.records.CommentInfo;
import pl.neene.haft.interaction.records.CommentSliceResponse;
import pl.neene.haft.interaction.repository.CommentRepository;
import pl.neene.haft.users.records.BasicUserInfo;
import pl.neene.haft.users.service.NeeNeUserService;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CommentService {
    private static final String COMMENT_NOT_FOUND = "Cannot find comment with provided id";

    private final CommentRepository commentRepository;
    private final PostService postService;
    private final CrossStitchPatternService patternService;
    private final ForumGroupService groupService;
    private final NeeNeUserService userService;

    @Transactional
    public CommentInfo addToPost(UUID userId, UUID postId, String content) {
        Post post = postService.getReadablePostOrThrow(postId, userId);

        Comment comment = new Comment()
                .setAuthor(userService.getReference(userId))
                .setPost(post)
                .setContent(content);

        return toCommentInfo(commentRepository.saveAndFlush(comment), 0, userService.basicUserInfoMapper(userId));
    }

    @Transactional
    public CommentInfo addToPattern(UUID userId, UUID patternId, String content) {
        CrossStitchPattern pattern = patternService.getReadablePatternOrThrow(patternId, userId);

        Comment comment = new Comment()
                .setAuthor(userService.getReference(userId))
                .setPattern(pattern)
                .setContent(content);

        return toCommentInfo(commentRepository.saveAndFlush(comment), 0, userService.basicUserInfoMapper(userId));
    }

    @Transactional
    public CommentInfo addReply(UUID userId, UUID commentId, String content) {
        Comment parent = commentRepository.findById(commentId)
                .orElseThrow(() -> new CommentNotFoundException(COMMENT_NOT_FOUND));
        Comment root = parent.getParent() != null ? parent.getParent() : parent;
        assertCanReadTarget(root, userId);

        Comment reply = new Comment()
                .setAuthor(userService.getReference(userId))
                .setParent(root)
                .setPost(root.getPost())
                .setPattern(root.getPattern())
                .setContent(content);

        return toCommentInfo(commentRepository.saveAndFlush(reply), 0, userService.basicUserInfoMapper(userId));
    }

    public CommentSliceResponse getPostComments(UUID userId, UUID postId, Instant afterTime, UUID afterId, int size) {
        postService.getReadablePostOrThrow(postId, userId);
        Pageable pageable = toPageable(afterTime, afterId, size);

        Slice<Comment> slice = afterTime == null
                ? commentRepository.findFirstByPost(postId, pageable)
                : commentRepository.findAfterByPost(postId, afterTime, afterId, pageable);
        return toSliceResponse(slice, userId);
    }

    public CommentSliceResponse getPatternComments(UUID userId, UUID patternId, Instant afterTime, UUID afterId, int size) {
        patternService.getReadablePatternOrThrow(patternId, userId);
        Pageable pageable = toPageable(afterTime, afterId, size);

        Slice<Comment> slice = afterTime == null
                ? commentRepository.findFirstByPattern(patternId, pageable)
                : commentRepository.findAfterByPattern(patternId, afterTime, afterId, pageable);
        return toSliceResponse(slice, userId);
    }

    @Transactional
    public CommentSliceResponse getReplies(UUID userId, UUID commentId, Instant afterTime, UUID afterId, int size) {
        Comment parent = commentRepository.findById(commentId)
                .orElseThrow(() -> new CommentNotFoundException(COMMENT_NOT_FOUND));
        assertCanReadTarget(parent, userId);
        Pageable pageable = toPageable(afterTime, afterId, size);

        Slice<Comment> slice = afterTime == null
                ? commentRepository.findFirstReplies(commentId, pageable)
                : commentRepository.findAfterReplies(commentId, afterTime, afterId, pageable);
        return toSliceResponse(slice, userId);
    }

    @Transactional
    public CommentInfo editComment(UUID userId, UUID commentId, String content) {
        Comment comment = commentRepository.findById(commentId)
                .filter(c -> c.getAuthor().getId().equals(userId))
                .orElseThrow(() -> new CommentNotFoundException(COMMENT_NOT_FOUND));

        comment.setContent(content).setEditedAt(Instant.now());
        Comment saved = commentRepository.save(comment);

        long replyCount = saved.getParent() != null ? 0 : replyCounts(List.of(saved.getId())).getOrDefault(saved.getId(), 0L);
        return toCommentInfo(saved, replyCount, userService.basicUserInfoMapper(userId));
    }

    @Transactional
    public void deleteComment(UUID userId, UUID commentId) {
        Comment comment = commentRepository.findById(commentId)
                .filter(c -> canDelete(c, userId))
                .orElseThrow(() -> new CommentNotFoundException(COMMENT_NOT_FOUND));

        commentRepository.delete(comment);
    }

    private void assertCanReadTarget(Comment comment, UUID userId) {
        if (comment.getPost() != null) postService.getReadablePostOrThrow(comment.getPost().getId(), userId);
        else patternService.getReadablePatternOrThrow(comment.getPattern().getId(), userId);
    }

    private boolean canDelete(Comment comment, UUID userId) {
        if (comment.getAuthor().getId().equals(userId)) return true;

        Post post = comment.getPost();
        if (post != null) {
            return post.getAuthor().getId().equals(userId)
                    || (post.getGroup() != null && groupService.isModerator(post.getGroup().getId(), userId));
        }

        CrossStitchPattern pattern = comment.getPattern();
        return pattern != null && pattern.getCreator().getId().equals(userId);
    }

    private static Pageable toPageable(Instant afterTime, UUID afterId, int size) {
        if ((afterTime == null) != (afterId == null))
            throw new BadRequestException("afterTime and afterId must be provided together");

        return PageRequest.of(0, Math.clamp(size, 1, 50));
    }

    private Map<UUID, Long> replyCounts(List<UUID> commentIds) {
        if (commentIds.isEmpty()) return Map.of();
        return commentRepository.countReplies(commentIds).stream()
                .collect(Collectors.toMap(ReplyCountView::getParentId, ReplyCountView::getCount));
    }

    private CommentSliceResponse toSliceResponse(Slice<Comment> slice, UUID userId) {
        List<Comment> comments = slice.getContent();
        List<UUID> rootIds = comments.stream().filter(c -> c.getParent() == null).map(Comment::getId).toList();
        Map<UUID, Long> counts = replyCounts(rootIds);
        Function<NeeNeUser, BasicUserInfo> toUserInfo = userService.basicUserInfoMapper(userId);

        return new CommentSliceResponse(
                comments.stream().map(c -> toCommentInfo(c, counts.getOrDefault(c.getId(), 0L), toUserInfo)).toList(),
                slice.hasNext()
        );
    }

    private CommentInfo toCommentInfo(Comment comment, long replyCount, Function<NeeNeUser, BasicUserInfo> toUserInfo) {
        return new CommentInfo(
                comment.getId(),
                comment.getParent() == null ? null : comment.getParent().getId(),
                toUserInfo.apply(comment.getAuthor()),
                comment.getContent(),
                replyCount,
                comment.getCreatedAt(),
                comment.getEditedAt()
        );
    }
}
