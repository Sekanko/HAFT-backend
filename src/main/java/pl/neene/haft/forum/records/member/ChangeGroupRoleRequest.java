package pl.neene.haft.forum.records.member;

import jakarta.validation.constraints.NotNull;
import pl.neene.haft.forum.enums.ForumGroupRole;

public record ChangeGroupRoleRequest(
        @NotNull(message = "Role is required")
        ForumGroupRole role
) {
}
