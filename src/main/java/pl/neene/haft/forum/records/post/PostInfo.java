package pl.neene.haft.forum.records.post;

import pl.neene.haft.interaction.records.InteractionStats;
import pl.neene.haft.users.records.BasicUserInfo;

import java.time.Instant;
import java.util.UUID;

public record PostInfo(
        UUID id,
        BasicUserInfo author,
        PostGroupInfo group,
        String content,
        String imgUrl,
        Instant postedAt,
        Instant editedAt,
        InteractionStats interactions
) {
}
