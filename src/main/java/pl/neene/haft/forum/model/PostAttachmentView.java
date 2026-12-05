package pl.neene.haft.forum.model;

import pl.neene.haft.media.model.Media;

import java.util.UUID;

public interface PostAttachmentView {
    UUID getPostId();
    Media getMedia();
}
