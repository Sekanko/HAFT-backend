package pl.neene.haft.interaction.records;

import jakarta.validation.constraints.NotNull;
import pl.neene.haft.interaction.enums.ReactionType;

public record ReactionRequest(
        @NotNull(message = "Reaction type is required")
        ReactionType type
) {
}
