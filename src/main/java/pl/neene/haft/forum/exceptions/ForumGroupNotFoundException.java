package pl.neene.haft.forum.exceptions;

import pl.neene.haft.common.exceptions.UnauthorizedException;

// "grupa nie istnieje" i "nie jesteś członkiem / nie możesz czytać" celowo dają ten sam wyjątek
public class ForumGroupNotFoundException extends UnauthorizedException {
    public ForumGroupNotFoundException(String message) {
        super(message);
    }
}
