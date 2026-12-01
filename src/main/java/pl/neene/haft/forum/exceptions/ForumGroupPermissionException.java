package pl.neene.haft.forum.exceptions;

import pl.neene.haft.common.exceptions.UnauthorizedException;

public class ForumGroupPermissionException extends UnauthorizedException {
    public ForumGroupPermissionException(String message) {
        super(message);
    }
}
