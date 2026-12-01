package pl.neene.haft.forum.exceptions;

import pl.neene.haft.common.exceptions.UnauthorizedException;

public class ForumGroupNotFoundException extends UnauthorizedException {
    public ForumGroupNotFoundException(String message) {
        super(message);
    }
}
