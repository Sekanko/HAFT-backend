package pl.neene.haft.forum.exceptions;

import pl.neene.haft.common.exceptions.UnauthorizedException;

public class PostNotFoundException extends UnauthorizedException {
    public PostNotFoundException(String message) {
        super(message);
    }
}
