package pl.neene.haft.media.exceptions;

import pl.neene.haft.common.exceptions.BadRequestException;

public class InvalidMediaException extends BadRequestException {
    public InvalidMediaException(String message) {
        super(message);
    }
}
