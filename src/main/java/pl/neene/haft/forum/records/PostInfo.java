package pl.neene.haft.forum.records;

import pl.neene.haft.users.records.BasicUserInfo;

import java.time.Instant;
import java.util.UUID;

public record PostInfo(
        UUID id,
        BasicUserInfo author,
        String content,
        String imgUrl,
        Instant postedAt
) {
}
