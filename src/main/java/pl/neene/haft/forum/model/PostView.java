package pl.neene.haft.forum.model;

import pl.neene.haft.auth.model.NeeNeUser;

import java.time.Instant;
import java.util.UUID;

public interface PostView {
    UUID getId();
    NeeNeUser getAuthor();
    String getContent();
    String getImgKey();
    Instant getCreatedAt();
    Instant getEditedAt();
    UUID getGroupId();
    String getGroupName();
}
