package pl.neene.haft.forum.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.common.services.S3Service;
import pl.neene.haft.forum.model.Post;
import pl.neene.haft.forum.model.PostView;
import pl.neene.haft.forum.records.*;
import pl.neene.haft.forum.repository.PostRepository;
import pl.neene.haft.users.records.BasicUserInfo;
import pl.neene.haft.users.service.NeeNeUserService;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PostService {
    private final PostRepository postRepository;
    private final S3Service s3Service;
    private final NeeNeUserService userService;
    private final ForumGroupService groupService;

    @Transactional
    public CreatePostResponse createPost(UUID userId, ForumPostRequest request, byte[] image) {
        String content = validateRequestAndReturnContent(request.content(), image);
        String imgKey = UUID.randomUUID().toString();

        s3Service.store(image, getPostImgS3PathFromKey(imgKey), true);

        NeeNeUser user = userService.getReference(userId);
        Post post =  new Post()
                .setAuthor(user)
                .setGroup(groupService.getReference(request.groupId()))
                .setContent(content)
                .setImgKey(imgKey);

        UUID postId = postRepository.save(post).getId();
        return new CreatePostResponse(postId);
    }

    @Transactional
    public EditPostResponse editPost(UUID userId, UUID postId, ForumPostRequest request, byte[] image) {
        String content = validateRequestAndReturnContent(request.content(), image);

        Post post = postRepository.findById(postId).orElseThrow();
        if (content != null) post.setContent(content);
        if (image != null) {
            String newImgKey = UUID.randomUUID().toString();
            String oldKey = post.getImgKey();
            post.setImgKey(newImgKey);
            s3Service.store(image, getPostImgS3PathFromKey(newImgKey), true);

            try {
                postRepository.save(post);
            } catch (RuntimeException e){
                s3Service.deleteObject(newImgKey, true);
            }

            s3Service.deleteObject(oldKey, true);
        }
        return new EditPostResponse(postId);
    }

    public PostInfo getPostById(UUID id) {
        Post post = postRepository.findWithUserById(id).orElseThrow();
        NeeNeUser author = post.getAuthor();
        BasicUserInfo authorInfo = userInfoFromAuthor(author);

        return new PostInfo(
                post.getId(),
                authorInfo,
                post.getContent(),
                s3Service.generateUrl(
                        getPostImgS3PathFromKey(post.getImgKey()),
                        true
                ),
                post.getCreatedAt()
        );
    }

    @Transactional
    public void deletePostById(UUID userId, UUID postId) {
        Post post = postRepository.findById(postId).orElseThrow();
        boolean isAllowed =
                post.getAuthor().getId().equals(userId)
                || (post.getGroup() != null && groupService.isModerator(post.getGroup().getId(), userId));

        if (!isAllowed) throw new RuntimeException("Post not found");

        s3Service.deleteObject(post.getImgKey(), true);
    }

    public PostSliceResponse getPosts(UUID userId, Pageable pageable) {
        Slice<PostView> slice = postRepository.findFeed(userId, pageable);
        return new PostSliceResponse(
                postViewSliceToInfoList(slice),
                slice.hasNext()
        );
    }

    public PostSliceResponse getGroupPosts(UUID userId, UUID groupId, Pageable pageable){
        if (!groupService.isMember(groupId, userId)) throw new RuntimeException();

        Slice<PostView> slice = postRepository.findByGroup(groupId, pageable);
        return new PostSliceResponse(
                postViewSliceToInfoList(slice),
                slice.hasNext()
        );
    }

    public PostSliceResponse getUserPosts(UUID userId, UUID authorId, Pageable pageable) {
        Slice<PostView> slice = postRepository.findByAuthor(userId, authorId, pageable);
        return new PostSliceResponse(
                postViewSliceToInfoList(slice),
                slice.hasNext()
        );
    }

    private String validateRequestAndReturnContent(String content, byte[] image){
        boolean isContentNotValid = content == null || content.isBlank();
        //todo custom exceptions
        if (isContentNotValid && image == null) throw new RuntimeException();

        return isContentNotValid ? null : content;
    }

    private String getPostImgS3PathFromKey(String imgKey){
        return  "/posts/" + imgKey + ".png";
    }

    private List<PostInfo> postViewSliceToInfoList(Slice<PostView> slice){
        return slice.stream().map(this::postInfoFromView).toList();
    }

    private BasicUserInfo userInfoFromAuthor(NeeNeUser author){
        return new BasicUserInfo(
                author.getId(),
                author.getFirstName(),
                author.getLastName(),
                userService.getAvatarUrl(author.getAvatarKey())
        );
    }

    private PostInfo postInfoFromView(PostView view){
        return new PostInfo(
                view.getId(),
                userInfoFromAuthor(view.getAuthor()),
                view.getContent(),
                s3Service.generateUrl(
                        getPostImgS3PathFromKey(view.getImgKey()),
                        true
                ),
                view.getCreatedAt()
        );
    }
}
