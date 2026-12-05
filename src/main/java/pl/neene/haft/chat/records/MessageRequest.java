package pl.neene.haft.chat.records;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.Length;

import java.util.List;
import java.util.UUID;

public record MessageRequest(
        @Length(max = 4000) String message,
        @Schema(description = "Ids of uploaded files with purpose `CHAT_ATTACHMENT`, in display order")
        @Size(max = 10, message = "Message cannot have more than 10 attachments")
        List<@NotNull UUID> mediaIds
) {
}
