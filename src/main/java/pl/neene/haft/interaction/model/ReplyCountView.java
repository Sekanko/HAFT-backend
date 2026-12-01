package pl.neene.haft.interaction.model;

import java.util.UUID;

public interface ReplyCountView {
    UUID getParentId();
    long getCount();
}
