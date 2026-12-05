package pl.neene.haft.forum.records.post;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

public record ForumPostRequest(
        @Size(max = 10000, message = "Post content cannot be longer than 10000 characters")
        String content,
        UUID groupId,
        @Schema(description = """
                Ids of uploaded files with purpose `POST_ATTACHMENT`, in display order.
                On edit this is the full new list: omit it to keep attachments, send `[]` to remove all.
                """)
        @Size(max = 10, message = "Post cannot have more than 10 attachments")
        List<@NotNull UUID> mediaIds
) {
}
