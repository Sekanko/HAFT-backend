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
import pl.neene.haft.forum.repository.PostRepository;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class PostService {
    private final PostRepository postRepository;
    private final NeeNeUserRepository userRepository;
    private final S3Service s3Service;

    @Transactional
    public CreatePostResponse createPost(UUID userId, CreatePostRequest request, byte[] image) {
        String content = validateRequestAndReturnContent(request.content(), image);
        String imgKey = UUID.randomUUID().toString();

        s3Service.store(image, getPostImgS3PathFromKey(imgKey), true);

        NeeNeUser user = userRepository.getReferenceById(userId);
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

    private String getPostImgS3PathFromKey(String imgKey){
        return  "/posts/" + imgKey + ".png";
    }
}
