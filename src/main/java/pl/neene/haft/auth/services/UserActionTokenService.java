package pl.neene.haft.auth.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import pl.neene.haft.auth.exceptions.InvalidActionTokenException;
import pl.neene.haft.auth.model.NeeNeUser;
import pl.neene.haft.auth.model.UserActionToken;
import pl.neene.haft.auth.model.UserActionTokenPurpose;
import pl.neene.haft.auth.repositories.UserActionTokenRepository;
import pl.neene.haft.common.utils.SecureTokens;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserActionTokenService {
    private final UserActionTokenRepository tokenRepository;

    @Transactional
    public String issue(NeeNeUser user, UserActionTokenPurpose purpose, Duration validity) {
        tokenRepository.deleteUnused(user.getId(), purpose);

        String rawToken = SecureTokens.generate();
        tokenRepository.save(new UserActionToken()
                .setUser(user)
                .setPurpose(purpose)
                .setTokenHash(SecureTokens.sha256(rawToken))
                .setExpiresAt(Instant.now().plus(validity)));
        return rawToken;
    }

    public UserActionToken getValid(String rawToken, UserActionTokenPurpose purpose) {
        return tokenRepository.findByTokenHashAndPurpose(SecureTokens.sha256(rawToken), purpose)
                .filter(token -> token.getUsedAt() == null)
                .filter(token -> token.getExpiresAt().isAfter(Instant.now()))
                .filter(token -> token.getUser().getDeletedAt() == null)
                .orElseThrow(InvalidActionTokenException::new);
    }

    @Transactional
    public NeeNeUser consume(String rawToken, UserActionTokenPurpose purpose) {
        UserActionToken token = getValid(rawToken, purpose);
        token.setUsedAt(Instant.now());
        return token.getUser();
    }

    public boolean wasIssuedRecently(UUID userId, UserActionTokenPurpose purpose, Duration cooldown) {
        return tokenRepository.existsByUser_IdAndPurposeAndCreatedAtAfter(userId, purpose, Instant.now().minus(cooldown));
    }
}
