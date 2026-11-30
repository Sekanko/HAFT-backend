package pl.neene.haft.forum.service;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;
import pl.neene.haft.common.services.S3Service;
import pl.neene.haft.forum.model.Post;
import pl.neene.haft.forum.records.CreatePostRequest;
import pl.neene.haft.forum.records.CreatePostResponse;
import pl.neene.haft.forum.records.PostInfo;
import pl.neene.haft.forum.repository.PostRepository;
import pl.neene.haft.users.records.BasicUserInfo;
import pl.neene.haft.users.service.NeeNeUserService;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PostService {
    private final PostRepository postRepository;
    private final S3Service s3Service;
    private final NeeNeUserService userService;

    @Transactional
    public CreatePostResponse createPost(UUID userId, CreatePostRequest request, byte[] image) {
        String content = validateRequestAndReturnContent(request.content(), image);
        String imgKey = UUID.randomUUID().toString();

        s3Service.store(image, getPostImgS3PathFromKey(imgKey), true);

        NeeNeUser user = userService.getReference(userId);
        Post post =  new Post()
                .setAuthor(user)
                .setGroup(null)
                .setContent(content)
                .setImgKey(imgKey);

        UUID postId = postRepository.save(post).getId();
        return new CreatePostResponse(postId);
    }

    private String validateRequestAndReturnContent(String content, byte[] image){
        boolean isContentNotValid = content == null || content.isBlank();
        //todo custom exceptions
        if (isContentNotValid && image == null) throw new RuntimeException();

        return isContentNotValid ? null : content;
    }

    public PostInfo getPostById(UUID id) {
        Post post = postRepository.findWithUserById(id).orElseThrow();
        NeeNeUser author = post.getAuthor();
        BasicUserInfo authorInfo = new BasicUserInfo(
                author.getId(),
                author.getFirstName(),
                author.getLastName(),
                userService.getAvatarUrl(author.getAvatarKey())
        );

        return new PostInfo(
                post.getId(),
                authorInfo,
                post.getContent(),
                s3Service.generateUrl(
                        getPostImgS3PathFromKey(post.getImgKey()),
                        true
                )
        );
    }

    private String getPostImgS3PathFromKey(String imgKey){
        return  "/posts/" + imgKey + ".png";
    }
}
