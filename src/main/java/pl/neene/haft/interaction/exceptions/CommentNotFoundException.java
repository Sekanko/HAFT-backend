package pl.neene.haft.interaction.exceptions;

import pl.neene.haft.common.exceptions.UnauthorizedException;

public class CommentNotFoundException extends UnauthorizedException {
    public CommentNotFoundException(String message) {
        super(message);
    }
}
