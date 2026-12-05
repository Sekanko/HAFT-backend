package pl.neene.haft.forum.records.group;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import pl.neene.haft.forum.enums.ForumGroupVisibility;

import java.util.UUID;

public record UpdateGroupRequest(
        @Size(max = 100, message = "Group name cannot be longer than 100 characters")
        String name,
        @Size(max = 2000, message = "Group description cannot be longer than 2000 characters")
        String description,
        ForumGroupVisibility visibility,
        @Schema(description = "Id of an uploaded file with purpose `GROUP_AVATAR`. Replaces the current avatar.")
        UUID avatarMediaId
) {
}
