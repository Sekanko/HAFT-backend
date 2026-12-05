package pl.neene.haft.users.records;

import io.swagger.v3.oas.annotations.media.Schema;
import pl.neene.haft.users.model.FriendshipRelation;

import java.util.UUID;

public record UserProfileResponse(
        UUID id,
        String username,
        String firstName,
        String lastName,
        String avatarUrl,
        @Schema(description = "Relation between the viewer and this user. `NONE` for anonymous viewers.")
        FriendshipRelation relation,
        @Schema(description = "Use it to accept, cancel or remove the friendship. `null` when `relation` is `SELF` or `NONE`.")
        UUID friendshipId
) {
}
