package pl.neene.haft.auth.exceptions;

import pl.neene.haft.common.exceptions.ConflictException;

public class UsernameAlreadyTakenException extends ConflictException {
    public UsernameAlreadyTakenException() {
        super("Username is already taken");
    }
}
