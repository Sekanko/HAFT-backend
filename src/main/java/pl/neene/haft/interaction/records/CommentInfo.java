package pl.neene.haft.interaction.records;

import pl.neene.haft.users.records.BasicUserInfo;

import java.time.Instant;
import java.util.UUID;

public record CommentInfo(
        UUID id,
        UUID parentId,
        BasicUserInfo author,
        String content,
        long replyCount,
        Instant createdAt,
        Instant editedAt
) {
}
