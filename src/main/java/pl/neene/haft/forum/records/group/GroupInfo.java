package pl.neene.haft.forum.records.group;

import pl.neene.haft.forum.enums.ForumGroupRole;
import pl.neene.haft.forum.enums.ForumGroupVisibility;

import java.time.Instant;
import java.util.UUID;

public record GroupInfo(
        UUID id,
        String name,
        String description,
        String avatarUrl,
        ForumGroupVisibility visibility,
        long memberCount,
        ForumGroupRole myRole,
        Instant createdAt
) {
}
