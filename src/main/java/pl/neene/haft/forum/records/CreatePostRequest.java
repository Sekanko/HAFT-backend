package pl.neene.haft.forum.records;

import java.util.UUID;

public record CreatePostRequest(
        String content,
        UUID groupId
) {
}
