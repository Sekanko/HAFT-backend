package pl.neene.haft.forum.exceptions;

import pl.neene.haft.common.exceptions.UnauthorizedException;

public class ForumGroupMemberNotFoundException extends UnauthorizedException {
    public ForumGroupMemberNotFoundException(String message) {
        super(message);
    }
}
