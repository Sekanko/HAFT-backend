package pl.neene.haft.interaction.model;

import pl.neene.haft.interaction.enums.ReactionType;

import java.util.UUID;

public interface TargetReactionCountView {
    UUID getTargetId();
    ReactionType getType();
    long getCount();
}
