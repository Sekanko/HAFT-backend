package pl.neene.haft.forum.records;

import java.util.UUID;

public record ForumPostRequest(
        String content,
        UUID groupId
) {
}
