package pl.neene.haft.forum.records.member;

import pl.neene.haft.forum.enums.ForumGroupRole;
import pl.neene.haft.users.records.BasicUserInfo;

import java.time.Instant;

public record GroupMemberInfo(
        BasicUserInfo user,
        ForumGroupRole role,
        Instant joinedAt
) {
}
