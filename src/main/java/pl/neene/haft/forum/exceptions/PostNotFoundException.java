package pl.neene.haft.forum.exceptions;

import pl.neene.haft.common.exceptions.UnauthorizedException;

// "nie istnieje" i "nie masz dostępu" celowo dają ten sam wyjątek (jak CrossStitchPatternNotFoundException)
public class PostNotFoundException extends UnauthorizedException {
    public PostNotFoundException(String message) {
        super(message);
    }
}
