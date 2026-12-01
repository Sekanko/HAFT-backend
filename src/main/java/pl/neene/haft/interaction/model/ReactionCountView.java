package pl.neene.haft.interaction.model;

import pl.neene.haft.interaction.enums.ReactionType;

public interface ReactionCountView {
    ReactionType getType();
    long getCount();
}
