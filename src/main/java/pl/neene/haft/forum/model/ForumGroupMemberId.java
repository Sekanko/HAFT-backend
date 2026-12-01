package pl.neene.haft.forum.model;

import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
public record ForumGroupMemberId(
        UUID userId,
        UUID forumGroupId
) implements Serializable {
}
