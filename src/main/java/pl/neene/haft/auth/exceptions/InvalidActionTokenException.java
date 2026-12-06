package pl.neene.haft.auth.exceptions;

import pl.neene.haft.common.exceptions.BadRequestException;

public class InvalidActionTokenException extends BadRequestException {
    public InvalidActionTokenException() {
        super("The link is invalid or has expired");
    }
}
