package pl.neene.haft.users.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import pl.neene.haft.auth.repositories.NeeNeUserRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class AccountDeletionJob {
    private static final int BATCH_SIZE = 50;

    private final NeeNeUserRepository userRepository;
    private final AccountDeletionService deletionService;

    @Scheduled(initialDelayString = "PT2M", fixedDelayString = "${app.account-deletion-check-interval:PT1H}")
    public void deleteDueAccounts() {
        List<UUID> dueIds = userRepository.findIdsDueForDeletion(Instant.now(), PageRequest.of(0, BATCH_SIZE));
        for (UUID userId : dueIds) {
            try {
                deletionService.deleteAccount(userId);
            } catch (RuntimeException e) {
                log.error("Cannot delete account {}", userId, e);
            }
        }
    }
}
