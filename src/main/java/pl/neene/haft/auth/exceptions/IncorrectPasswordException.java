package pl.neene.haft.auth.exceptions;

import pl.neene.haft.common.exceptions.ForbiddenException;

public class IncorrectPasswordException extends ForbiddenException {
    public IncorrectPasswordException() {
        super("Password was incorrect");
    }
}
