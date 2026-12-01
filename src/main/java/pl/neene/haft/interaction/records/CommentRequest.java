package pl.neene.haft.interaction.records;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(
        @NotBlank(message = "Comment cannot be blank")
        @Size(max = 2000, message = "Comment cannot be longer than 2000 characters")
        String content
) {
}
