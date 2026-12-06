package pl.neene.haft.auth.services;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pl.neene.haft.auth.repositories.UserActionTokenRepository;

import java.time.Duration;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserActionTokenCleanupJob {
    private static final Duration KEEP_EXPIRED_FOR = Duration.ofDays(7);

    private final UserActionTokenRepository tokenRepository;

    @Transactional
    @Scheduled(initialDelayString = "PT10M", fixedDelayString = "PT24H")
    public void removeExpiredTokens() {
        int removed = tokenRepository.deleteExpiredBefore(Instant.now().minus(KEEP_EXPIRED_FOR));
        if (removed > 0) log.info("Removed {} expired user action tokens", removed);
    }
}
