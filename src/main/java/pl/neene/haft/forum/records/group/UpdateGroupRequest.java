package pl.neene.haft.forum.records.group;

import jakarta.validation.constraints.Size;
import pl.neene.haft.forum.enums.ForumGroupVisibility;

public record UpdateGroupRequest(
        @Size(max = 100, message = "Group name cannot be longer than 100 characters")
        String name,
        @Size(max = 2000, message = "Group description cannot be longer than 2000 characters")
        String description,
        ForumGroupVisibility visibility
) {
}
