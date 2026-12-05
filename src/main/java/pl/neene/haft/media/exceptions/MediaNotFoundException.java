package pl.neene.haft.media.exceptions;

import pl.neene.haft.common.exceptions.NotFoundException;

public class MediaNotFoundException extends NotFoundException {
    public MediaNotFoundException() {
        super("Media not found");
    }
}
