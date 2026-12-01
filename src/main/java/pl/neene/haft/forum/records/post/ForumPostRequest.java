package pl.neene.haft.forum.records.post;

import jakarta.validation.constraints.Size;

import java.util.UUID;

public record ForumPostRequest(
        @Size(max = 10000, message = "Post content cannot be longer than 10000 characters")
        String content,
        UUID groupId
) {
}
